create table inbox (
    evento_id  uuid        primary key,
    tipo       text        not null,
    tratado_em timestamptz not null default now()
);
create index inbox_antiga on inbox (tratado_em);
comment on table inbox is 'eventos já tratados, gravados na mesma transação do efeito: o mesmo evento nunca é aplicado duas vezes';
