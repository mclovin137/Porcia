-- Só os pedidos que ainda guardam e-mail interessam à rotina que os apaga. O índice encolhe junto com eles.
create index pedido_com_email on pedido (alterado_em) where email <> '';
create index outbox_enviada on outbox (enviado_em) where enviado_em is not null;
comment on index outbox_enviada is 'a limpeza acha o que saiu há mais de sete dias sem ler a tabela inteira';
