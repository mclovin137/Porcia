-- Quem comprou, visto da borda: um HMAC da rede, feito no Worker. O endereço nunca chega aqui, e a marca sai no fim do período do teto.
alter table pedido add column visitante text;
create index pedido_por_visitante on pedido (visitante, criado_em) where visitante is not null;
