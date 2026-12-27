# Arquitetura

```mermaid
flowchart LR
  pessoa[Navegador] --> entrada[Traefik ou Worker]
  entrada --> loja[Página]
  entrada --> catalogo
  entrada --> pedidos
  pedidos --> pagamento[pagamento falso]
  catalogo --> pg[(PostgreSQL)]
  pedidos --> pg
  pagamento --> pg
  catalogo --> s3[(S3: fotos)]
  pedidos --> dynamo[(DynamoDB: carrinho)]
  catalogo -- ProdutoAlterado --> sqs[[SQS]]
  sqs --> pedidos
  pedidos -- PedidoConfirmado --> sqs
  pedidos --> email[E-mail]
```

## Uma compra

1. O checkout chega com `Idempotency-Key`. Se a chave já tem pedido, ele é devolvido.
2. Com a fila de entrada ligada, só passa quem recebeu a vez.
3. Numa transação: grava o pedido e reserva cada produto, na ordem do id. Faltou um, nada fica gravado.
4. Fora da transação: cobra, com 800 ms para tudo, uma nova tentativa e disjuntor.
5. Aprovado, recusado ou sem resposta: `CONFIRMADO`, `RECUSADO` ou `EM_ANALISE`. Estado, estoque e evento mudam na mesma transação.
6. A outbox leva `PedidoConfirmado` até quem envia o e-mail.

A rotina de conciliação roda a cada 2 segundos e resolve o que ficou para trás. Dentro da validade, ela cobra de novo, o que não duplica nada. Vencida, ela pede o cancelamento, e o pagamento responde o que de fato aconteceu.

Estados, prazos e compensação estão em [saga-da-compra.md](saga-da-compra.md).

## Eventos

Evento sai pela outbox, na transação do dado, e é entregue pelo menos uma vez. Quem recebe grava a `inbox` na mesma transação do efeito, então a repetição não faz nada. A exceção é o e-mail, que não cabe numa transação: cair entre o envio e a gravação repete a mensagem, com o mesmo `Message-ID` ([decisão 0004](../adr/README.md)).

| Evento | De | Para | Também protege |
|---|---|---|---|
| `ProdutoAlterado` | catálogo | cópia do produto em pedidos | A versão: evento atrasado não volta o preço |
| `PedidoConfirmado` | pedidos | aviso por e-mail | Um aviso por pedido, com posse de um minuto |

## Quando a rede divide os serviços

| Fluxo | Escolha | Na partição |
|---|---|---|
| Reservar e vender | CP | Sem o banco, a compra é recusada. Nunca vende o que não tem |
| Cobrar | CP | O pedido fica em análise com o estoque preso até o pagamento responder |
| Vitrine e disponibilidade | AP | A página guardada responde por até 60 s; a faixa de estoque, por 1 s. A reserva dá a palavra final |
| Preço em pedidos | AP | Vale a cópia local. O total que a pessoa viu é conferido no checkout |
| Carrinho | CP na leitura | Leitura consistente no DynamoDB. Sem ele, o carrinho não abre |
| Frete | AP | Sem o Ariel, vale a tabela da loja |
| E-mail | AP | Sai depois, pela outbox |

A escolha dos bancos por causa disso está na [decisão 0019](../adr/README.md).

## O que muda na loja pública

| Parte | Local | Público |
|---|---|---|
| Fotos | S3, endereço assinado de 10 min | Arquivos junto com a página |
| Carrinho | DynamoDB | PostgreSQL |
| Eventos | SQS | Catálogo chama pedidos por HTTP; pedidos trata os seus no processo |
| Pagamento | Serviço separado | Dentro de pedidos |
| E-mail | Mailpit | Simulado, para ninguém usar a loja para mandar e-mail a terceiros |
| Entrada | Traefik | Worker da Cloudflare |
