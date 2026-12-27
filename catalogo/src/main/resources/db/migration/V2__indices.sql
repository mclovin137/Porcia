-- A vitrine lê os ativos na ordem do nome e para na 25ª linha. A busca por um trecho raro ainda pode ler a tabela inteira: para isso seria preciso
-- a extensão pg_trgm, que depende de permissão no banco (docs/pendencias.md).
create index produto_vitrine on produto (nome, id) where ativo;
create index outbox_enviada on outbox (enviado_em) where enviado_em is not null;
comment on index outbox_enviada is 'a limpeza acha o que saiu há mais de sete dias sem ler a tabela inteira';
