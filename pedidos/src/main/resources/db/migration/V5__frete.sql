alter table pedido add column uf text;
alter table pedido add column frete_centavos bigint not null default 0 check (frete_centavos >= 0);

create table frete_cotado (
    sessao         text        primary key,
    uf             text        not null,
    carrinho       text        not null,
    centavos       bigint      not null check (centavos >= 0),
    prazo_dias     integer     not null,
    transportadora text        not null,
    vence_em       timestamptz not null
);
comment on column frete_cotado.carrinho is 'resumo do carrinho cotado: mudou o carrinho, a cotação não serve mais';
