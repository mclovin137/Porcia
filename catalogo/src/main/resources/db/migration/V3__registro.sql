-- Quem mudou o quê, quando e com que resultado. Sem dado pessoal: nem e-mail, nem sessão, nem marca de visitante.
create table registro (
    id         bigint      generated always as identity primary key,
    quando     timestamptz not null default now(),
    quem       text        not null,
    acao       text        not null,
    alvo       text        not null,
    resultado  text        not null,
    correlacao uuid        not null
);
create index registro_por_correlacao on registro (correlacao);
create index registro_por_data on registro (quando);
create function registro_so_inclui() returns trigger language plpgsql as $$
begin
    raise exception 'registro só aceita inclusão';
end $$;
create trigger registro_so_inclui before update on registro for each statement execute function registro_so_inclui();
