#!/usr/bin/env bash
# Provas no cluster local, com carga rodando:
#   scripts/provas.sh publicacao   troca as versões de todos os serviços; nenhuma resposta HTTP pode falhar
#   scripts/provas.sh queda        mata pedidos e pagamento à força várias vezes; depois confere estoque, cobrança e e-mail
#   scripts/provas.sh escala       força o catálogo a crescer; nenhuma resposta pode falhar enquanto escala
#   scripts/provas.sh rede         tenta caminhos que a política de rede tem de barrar
set -euo pipefail
cd "$(dirname "$0")/.."
export KUBECONFIG="${KUBECONFIG:-$PWD/.contexto/kubeconfig}"
PORCIA_ADMIN_TOKEN=$(scripts/porcia token); export PORCIA_ADMIN_TOKEN
LOJA=porcia; APOIO=porcia-apoio
sql() { kubectl -n "$APOIO" exec -i postgres-0 -- psql -U postgres -d porcia -X -A -t -v ON_ERROR_STOP=1 -c "$1"; }

publicacao() {
  DURACAO=${DURACAO:-150s} k6 run --quiet carga/constante.js > .contexto/publicacao.txt 2>&1 & local carga=$!
  sleep 15
  kubectl -n "$LOJA" rollout restart deploy > /dev/null
  for d in catalogo pedidos pagamento loja; do kubectl -n "$LOJA" rollout status "deploy/$d" --timeout 4m; done
  kill -0 "$carga" 2> /dev/null || { echo "a carga terminou antes da publicação: aumente DURACAO" >&2; exit 1; }
  wait "$carga" || { grep -oE 'error="[^"]*' .contexto/publicacao.txt | cut -c1-60 | sort | uniq -c | sort -rn | head || true; tail -40 .contexto/publicacao.txt; echo "houve falha durante a publicação" >&2; exit 1; }
  grep -E 'http_reqs|http_req_failed|vendidos' .contexto/publicacao.txt
  echo "publicação sem erro HTTP"
}

escala() {
  PAGINAS=${PAGINAS:-250} COMPRAS=2 DURACAO=${DURACAO:-90s} k6 run --quiet carga/constante.js > .contexto/escala.txt 2>&1 & local carga=$!
  local maior=0 n
  while kill -0 "$carga" 2> /dev/null; do
    n=$(kubectl -n "$LOJA" get endpointslices -l kubernetes.io/service-name=catalogo -o 'jsonpath={range .items[*].endpoints[*]}{.conditions.ready}{"\n"}{end}' | grep -c true || true)
    [ "$n" -gt "$maior" ] && { maior=$n; echo "réplicas prontas: $n"; }
    sleep 3
  done
  wait "$carga" || { tail -25 .contexto/escala.txt; echo "houve falha enquanto escalava" >&2; exit 1; }
  grep -E 'http_reqs|http_req_failed\.' .contexto/escala.txt
  [ "$maior" -gt 2 ] || { echo "não chegou a escalar: aumente PAGINAS" >&2; exit 1; }
}

queda() {
  local inicio; inicio=$(sql 'select now()')
  TOLERAR_FALHAS=sim DURACAO=${DURACAO:-90s} k6 run --quiet carga/constante.js > .contexto/queda.txt 2>&1 & local carga=$!
  sleep 12
  for i in 1 2 3 4 5; do
    kubectl -n "$LOJA" delete pod -l app=pedidos --grace-period=0 --force 2> /dev/null
    [ $((i % 2)) = 0 ] && kubectl -n "$LOJA" delete pod -l app=pagamento --grace-period=0 --force 2> /dev/null
    sleep 14
  done
  wait "$carga" || { tail -20 .contexto/queda.txt; exit 1; }
  kubectl -n "$LOJA" rollout status deploy/pedidos --timeout 3m > /dev/null
  echo "esperando as rotinas terminarem o que ficou no meio"
  for _ in $(seq 1 80); do
    [ "$(sql "select (select count(*) from pedidos.pedido where estado in ('RESERVADO','EM_ANALISE')) + (select count(*) from pedidos.pedido p left join pedidos.aviso a on a.pedido_id = p.id and a.enviado_em is not null where p.estado = 'CONFIRMADO' and a.pedido_id is null)")" = 0 ] && break
    sleep 3
  done
  echo "pedidos por estado desde o início:"; sql "select estado, count(*) from pedidos.pedido where criado_em >= '$inicio' group by 1"
  local estoque cobranca aviso
  estoque=$(sql 'select count(*) from pedidos.conferencia where not certo')
  # Cobrança aprovada sem pedido confirmado, ou pedido confirmado sem cobrança aprovada.
  cobranca=$(sql "select count(*) from pedidos.pedido p full join (select * from pagamento.cobranca where situacao = 'APROVADA') c on c.pedido_id = p.id where (p.estado = 'CONFIRMADO') is distinct from (c.pedido_id is not null)")
  aviso=$(sql "select count(*) from pedidos.pedido p left join pedidos.aviso a on a.pedido_id = p.id where p.estado = 'CONFIRMADO' and a.enviado_em is null")
  echo "estoque que não fecha: $estoque; cobrança sem pedido ou pedido sem cobrança: $cobranca; confirmado sem e-mail: $aviso"
  python3 scripts/conferir-correio.py "$(sql "select count(*) from pedidos.pedido where estado = 'CONFIRMADO'")"
  [ "$estoque$cobranca$aviso" = 000 ]
}

# A tentativa sai de um pod temporário com o rótulo do serviço, então vale a mesma política que vale para ele.
tentar() {
  local app=$1 alvo=$2 porta=$3 pod="prova-$RANDOM"
  sed "s/POD/$pod/; s/APP/$app/; s/ALVO/$alvo/; s/PORTA/$porta/" <<'POD' | kubectl -n "$LOJA" apply -f - > /dev/null
apiVersion: v1
kind: Pod
metadata: {name: POD, labels: {app: APP}}
spec:
  restartPolicy: Never
  automountServiceAccountToken: false
  securityContext: {runAsNonRoot: true, runAsUser: 10001, seccompProfile: {type: RuntimeDefault}}
  containers:
    - name: nc
      image: busybox:1.37
      # Nunca fica pronto: tem o rótulo do serviço, mas não pode receber pedidos de clientes.
      readinessProbe: {exec: {command: ["false"]}}
      # As regras de rede levam um instante para valer num pod novo.
      command: [sh, -c, "sleep 3; nc -z -w 3 ALVO PORTA 2> /dev/null && echo abriu || echo barrado"]
      securityContext: {allowPrivilegeEscalation: false, capabilities: {drop: [ALL]}}
POD
  kubectl -n "$LOJA" wait "pod/$pod" --for=jsonpath='{.status.phase}'=Succeeded --timeout=90s > /dev/null
  kubectl -n "$LOJA" logs "$pod"
  kubectl -n "$LOJA" delete pod "$pod" --wait=false > /dev/null
}
rede() {
  local falhas=0
  while read -r app alvo porta esperado <&3; do
    local r; r=$(tentar "$app" "$alvo" "$porta")
    echo "$app -> $alvo:$porta  $r"
    [ "$r" = "$esperado" ] || falhas=1
  done 3<<'CASOS'
catalogo postgres.porcia-apoio 5432 abriu
catalogo pagamento 80 barrado
catalogo mailpit.porcia-apoio 1025 barrado
loja postgres.porcia-apoio 5432 barrado
pagamento floci.porcia-apoio 4566 barrado
pagamento 1.1.1.1 443 barrado
pedidos pagamento 80 abriu
CASOS
  [ "$falhas" = 0 ]
}

case "${1:-}" in publicacao | queda | escala | rede) mkdir -p .contexto; "$1" ;; *) sed -n '2,6p' "$0" | cut -c3-; exit 2 ;; esac
