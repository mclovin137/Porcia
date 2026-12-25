#!/usr/bin/env bash
# Black Friday no cluster local, com relatório em loja/publico/relatorio.json e relatorio/.
# Uso: [USUARIOS=2000] [COMPRAS=200] [SUBIDA=60s] [DURACAO=120s] [ORIGEM="notebook, 16 GB"] scripts/carga.sh
set -euo pipefail
cd "$(dirname "$0")/.."
command -v k6 > /dev/null || { echo "falta instalar: k6" >&2; exit 1; }
export KUBECONFIG="${KUBECONFIG:-$PWD/.contexto/kubeconfig}"
PORCIA_ADMIN_TOKEN=$(scripts/porcia token); export PORCIA_ADMIN_TOKEN
mkdir -p relatorio; rm -f relatorio/amostras.csv relatorio/replicas.csv relatorio/resumo.json relatorio/saida.txt

amostrar_replicas() {
  while sleep 5; do echo "$(date +%s),$(kubectl -n porcia get pods -l app=catalogo -o 'jsonpath={range .items[*]}{.status.conditions[?(@.type=="Ready")].status} {end}' | grep -o True | wc -l)"; done
}
amostrar_replicas > relatorio/replicas.csv & vigia=$!
trap 'kill "$vigia" 2> /dev/null || true' EXIT

codigo=0
RESUMO=relatorio/resumo.json k6 run --quiet --out csv=relatorio/amostras.csv carga/black-friday.js > relatorio/saida.txt 2>&1 || codigo=$?
kill "$vigia" 2> /dev/null || true
grep -E 'CONTA|level=error|thresholds' relatorio/saida.txt || true
[ -s relatorio/resumo.json ] || { tail -30 relatorio/saida.txt; exit 1; }
python3 carga/relatorio.py
rm -f relatorio/amostras.csv
exit "$codigo"
