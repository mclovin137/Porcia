-- Quem comprou, visto da borda: um HMAC da rede e outro da rede maior em volta dela, feitos no Worker. O endereço nunca chega aqui, e as marcas
-- saem na primeira limpeza depois do período do teto.
alter table pedido add column visitante text, add column vizinhanca text;
create index pedido_por_vizinhanca on pedido (vizinhanca, criado_em) where vizinhanca is not null;
