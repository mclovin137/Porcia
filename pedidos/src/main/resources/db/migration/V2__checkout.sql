-- A conta do estoque é uma regra do banco: nenhuma transação que a quebre consegue terminar.
create table estoque (
    produto_id bigint  primary key,
    inicial    integer not null check (inicial >= 0),
    disponivel integer not null check (disponivel >= 0),
    reservado  integer not null default 0 check (reservado >= 0),
    vendido    integer not null default 0 check (vendido >= 0),
    constraint conta_do_estoque check (inicial = disponivel + reservado + vendido)
) with (fillfactor = 50);

create table pedido (
    id             uuid        primary key,
    sessao         text        not null,
    chave          text        not null,
    resumo         text        not null,
    estado         text        not null check (estado in ('RESERVADO', 'EM_ANALISE', 'CONFIRMADO', 'RECUSADO', 'EXPIRADO')),
    email          text        not null,
    total_centavos bigint      not null check (total_centavos > 0),
    validade       timestamptz not null,
    criado_em      timestamptz not null default now(),
    alterado_em    timestamptz not null default now(),
    constraint pedido_unico_por_chave unique (sessao, chave)
);
comment on column pedido.resumo is 'resumo do que foi pedido: a mesma chave com outro conteúdo é recusada';

create table pedido_item (
    pedido_id      uuid    not null references pedido,
    produto_id     bigint  not null references estoque,
    nome           text    not null,
    quantidade     integer not null check (quantidade > 0),
    preco_centavos integer not null check (preco_centavos > 0),
    primary key (pedido_id, produto_id)
);
create index pedido_item_produto on pedido_item (produto_id);

-- Refaz o estoque a partir dos pedidos. "certo" tem de ser verdadeiro em todas as linhas, a qualquer momento.
create view conferencia as
select e.produto_id, e.inicial, e.disponivel, e.reservado, e.vendido,
       coalesce(i.reservado, 0) as reservado_nos_pedidos, coalesce(i.vendido, 0) as vendido_nos_pedidos,
       e.inicial = e.disponivel + e.reservado + e.vendido
           and e.reservado = coalesce(i.reservado, 0) and e.vendido = coalesce(i.vendido, 0) as certo
  from estoque e
  left join (select pi.produto_id,
                    sum(pi.quantidade) filter (where p.estado in ('RESERVADO', 'EM_ANALISE')) as reservado,
                    sum(pi.quantidade) filter (where p.estado = 'CONFIRMADO') as vendido
               from pedido_item pi join pedido p on p.id = pi.pedido_id
              group by pi.produto_id) i using (produto_id);
