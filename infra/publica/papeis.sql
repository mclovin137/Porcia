-- Rodar uma vez no Neon, como dono do banco, trocando as senhas. Um papel por serviço, cada um dono só do próprio esquema.
--   psql "$URL_DO_DONO" -v senha_catalogo=... -v senha_pedidos=... -f infra/publica/papeis.sql
create role catalogo login password :'senha_catalogo';
create role pedidos login password :'senha_pedidos';
grant catalogo, pedidos to current_user;
create schema catalogo authorization catalogo;
create schema pedidos authorization pedidos;
revoke all on schema public from public;
