alter table pedido add column cenario text;
alter table pedido add column proxima_consulta timestamptz not null default now() + interval '10 seconds';
comment on column pedido.cenario is 'o que o pagamento falso deve responder';
comment on column pedido.proxima_consulta is 'quando a rotina volta a perguntar ao pagamento; também serve de posse entre réplicas';
create index pedido_em_aberto on pedido (proxima_consulta) where estado in ('RESERVADO', 'EM_ANALISE');

create table outbox (
    id         uuid primary key,
    sequencia  bigint generated always as identity,
    tipo       text        not null,
    corpo      text        not null,
    criado_em  timestamptz not null default now(),
    enviado_em timestamptz
);
create index outbox_pendente on outbox (sequencia) where enviado_em is null;

create table aviso (
    pedido_id  uuid        primary key references pedido,
    posse_ate  timestamptz not null,
    enviado_em timestamptz
);
comment on table aviso is 'um e-mail de confirmação por pedido, mesmo que o evento chegue mais de uma vez';
