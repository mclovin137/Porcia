create table if not exists cobranca (
    pedido_id      uuid        primary key,
    valor_centavos bigint      not null check (valor_centavos >= 0),
    situacao       text        not null check (situacao in ('APROVADA', 'RECUSADA', 'CANCELADA')),
    criada_em      timestamptz not null default now()
);
comment on table cobranca is 'pagamento de mentira: nenhum dado de cartão entra aqui';
