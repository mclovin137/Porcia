create table produto (
    id            bigint generated always as identity primary key,
    nome          text        not null check (length(nome) between 1 and 120),
    descricao     text        not null default '' check (length(descricao) <= 1000),
    busca         text        not null,
    preco_centavos integer    not null check (preco_centavos between 1 and 10000000),
    peso_gramas   integer     not null check (peso_gramas between 1 and 100000),
    volume_cm3    integer     not null check (volume_cm3 between 1 and 1000000),
    foto          text,
    ativo         boolean     not null default true,
    versao        bigint      not null default 1,
    alterado_em   timestamptz not null default now()
);
comment on column produto.busca is 'nome e descrição em minúsculas e sem acento';

create table outbox (
    id         uuid primary key,
    sequencia  bigint generated always as identity,
    tipo       text        not null,
    corpo      text        not null,
    criado_em  timestamptz not null default now(),
    enviado_em timestamptz
);
create index outbox_pendente on outbox (sequencia) where enviado_em is null;
