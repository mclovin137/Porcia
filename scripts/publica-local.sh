#!/usr/bin/env bash
# Prova a versão pública sem conta nenhuma: PostgreSQL, catálogo, pedidos e o Worker da Cloudflare rodando aqui, e o mesmo contrato da loja local.
# Uso: IMAGEM_CATALOGO=... IMAGEM_PEDIDOS=... scripts/publica-local.sh
set -euo pipefail
cd "$(dirname "$0")/.."
PORCIA_ADMIN_TOKEN=$(openssl rand -hex 24); PORCIA_EVENTOS_TOKEN=$(openssl rand -hex 24); PORCIA_BORDA_SEGREDO=$(openssl rand -hex 24); SEGREDO_DO_VISITANTE=$(openssl rand -hex 24)
export PORCIA_ADMIN_TOKEN PORCIA_EVENTOS_TOKEN PORCIA_BORDA_SEGREDO
compose() { docker compose -f infra/publica/compose.yaml "$@"; }
mkdir -p .contexto
encerrar() { [ -n "${worker:-}" ] && kill -- "-$worker" 2> /dev/null; compose down -v > /dev/null 2>&1 || true; }
trap encerrar EXIT

compose up -d --wait banco > /dev/null
compose exec -T banco psql -q -U postgres -d porcia -v ON_ERROR_STOP=1 -v senha_catalogo=local-catalogo -v senha_pedidos=local-pedidos -f /papeis.sql
compose up -d > /dev/null
loja/montar.sh > /dev/null
(cd loja && npm ci --ignore-scripts --no-audit --no-fund > /dev/null)
setsid loja/node_modules/.bin/wrangler dev --config loja/wrangler.jsonc --port 8787 --ip 127.0.0.1 --var CATALOGO:http://127.0.0.1:8181 --var PEDIDOS:http://127.0.0.1:8182 --var "SEGREDO_DA_BORDA:$PORCIA_BORDA_SEGREDO" --var "SEGREDO_DO_VISITANTE:$SEGREDO_DO_VISITANTE" > .contexto/worker.txt 2>&1 & worker=$!

for _ in $(seq 60); do curl -fs -o /dev/null http://127.0.0.1:8787/api/v1/produtos && curl -fs -o /dev/null "http://127.0.0.1:8182/api/v1/disponibilidade?produto=1" && break; sleep 2; done
# A administração não passa pelo Worker: produto vai direto ao catálogo e estoque direto a pedidos.
python3 scripts/semear.py http://127.0.0.1:8181 --pedidos http://127.0.0.1:8182 > /dev/null
{ python3 scripts/verificar-contrato.py tests/contrato/casos.json --base-url http://127.0.0.1:8787 && python3 scripts/contrato.py http://127.0.0.1:8787 && python3 scripts/prova-teto.py http://127.0.0.1:8787 && [ "$(curl -s -o /dev/null -w "%{http_code}" http://127.0.0.1:8182/api/v1/carrinho)" = 401 ] && echo "ok     sem o Worker, a loja não responde"; } || { compose logs --tail 30; tail -20 .contexto/worker.txt; exit 1; }
docker stats --no-stream --format '{{.Name}} {{.MemUsage}}' | grep porcia-publica
