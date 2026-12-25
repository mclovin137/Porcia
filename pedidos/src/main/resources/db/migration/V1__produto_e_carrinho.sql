create table produto (
    id             bigint  primary key,
    nome           text    not null,
    preco_centavos integer not null check (preco_centavos > 0),
    peso_gramas    integer not null,
    volume_cm3     integer not null,
    ativo          boolean not null,
    versao         bigint  not null
);
comment on table produto is 'cópia do catálogo, atualizada pelo evento ProdutoAlterado; o checkout cobra o preço daqui';

create table carrinho_item (
    sessao         text        not null,
    produto        bigint      not null,
    quantidade     integer     not null check (quantidade between 1 and 10),
    preco_centavos integer     not null,
    vence_em       timestamptz not null,
    primary key (sessao, produto)
);
create index carrinho_item_vencido on carrinho_item (vence_em);
comment on table carrinho_item is 'usada só quando porcia.carrinho.onde=postgres (loja pública)';
