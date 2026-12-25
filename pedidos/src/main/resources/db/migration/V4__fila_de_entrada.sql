create sequence fila_numero;
create table fila (
    sessao    text        primary key,
    numero    bigint      not null default nextval('fila_numero'),
    entrou_em timestamptz not null default now(),
    passe_ate timestamptz
);
comment on column fila.passe_ate is 'até quando a sessão pode comprar; nulo enquanto espera';

create table fila_ritmo (
    unica     boolean     primary key default true check (unica),
    liberados bigint      not null,
    medido_em timestamptz not null
);
insert into fila_ritmo (liberados, medido_em) values (0, now());
