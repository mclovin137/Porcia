#!/bin/sh
# Um papel por serviço, dono só do próprio esquema. Roda na criação do banco (docker-entrypoint-initdb.d).
set -eu
for servico in catalogo pedidos pagamento; do
  senha=$(cat "/senhas/$servico")
  psql -v ON_ERROR_STOP=1 -v papel="$servico" -v senha="$senha" --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<'SQL'
create role :"papel" login password :'senha';
create schema :"papel" authorization :"papel";
SQL
done
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" -c 'revoke all on schema public from public'
