# Saga da compra

A compra passa por dois serviços, pedidos e pagamento, cada um com o próprio banco. Não há transação entre eles. Pedidos conduz a saga: guarda o estado, decide o passo seguinte e desfaz a reserva quando a venda não acontece.

## Estados

```mermaid
stateDiagram-v2
  [*] --> RESERVADO: reserva o estoque
  RESERVADO --> CONFIRMADO: pagamento aprovado
  RESERVADO --> RECUSADO: pagamento recusado
  RESERVADO --> EM_ANALISE: sem resposta em 800 ms
  RESERVADO --> EXPIRADO: venceu e foi cancelado
  EM_ANALISE --> CONFIRMADO: conciliação achou aprovação
  EM_ANALISE --> RECUSADO: conciliação achou recusa
  EM_ANALISE --> EXPIRADO: venceu e foi cancelado
  CONFIRMADO --> [*]
  RECUSADO --> [*]
  EXPIRADO --> [*]
```

`CONFIRMADO`, `RECUSADO` e `EXPIRADO` são finais. Toda mudança exige o estado anterior (`PedidoDAO.mudar`), então duas respostas simultâneas nunca valem as duas.

## Passos e compensação

| Passo | Onde | Transação | Se falhar |
|---|---|---|---|
| 1. Gravar o pedido e reservar o estoque | `GravarReservaActor` | Uma, em pedidos | Nada fica gravado |
| 2. Cobrar | `CobrarPedidoActor` → pagamento | Uma, no pagamento. Pode ser repetida: a primeira decisão vale | `EM_ANALISE`, e a conciliação assume |
| 3. Vender e gravar `PedidoConfirmado` na outbox | `ConcluirPedidoActor` | Uma, em pedidos | O pedido continua em aberto, e a conciliação refaz |
| 3c. **Compensação:** devolver o estoque | `ConcluirPedidoActor` | Uma, em pedidos | Igual ao passo 3 |
| 4. Avisar por e-mail | `AvisarConfirmacaoActor`, pelo evento | Registro do envio e inbox, juntos | O evento é entregue de novo. Falha aqui não desfaz a venda |

A cobrança aprovada nunca é estornada, porque a única situação que pediria estorno é impedida antes. Antes de devolver uma reserva vencida, pedidos cancela a cobrança. O cancelamento grava uma marca que barra a cobrança atrasada; se ela já passou, a resposta é "aprovada" e o pedido é confirmado.

## Prazos

| Prazo | Valor | Configuração |
|---|---|---|
| Resposta à pessoa, com uma nova tentativa | 800 ms | `CobradorComPrazo` |
| Chamada ao pagamento na conciliação | 2 s | `PagamentoHttp` |
| Validade da reserva | 10 min | `porcia.reserva.validade` |
| Primeira conciliação | 10 s depois de criar, ou 5 s depois de entrar em análise | `pedido.proxima_consulta` |
| Posse de um pedido por uma réplica | 30 s | `PedidoDAO.assumirEmAberto` |
| Intervalo da rotina | 2 s; 5 s na loja pública | `porcia.reserva.intervalo` |

## Conciliação

`ConciliarPedidosActor` pega até 50 pedidos em aberto por vez. Dentro da validade, cobra de novo. Vencido, pede o cancelamento. Nos dois casos, a resposta do pagamento leva ao estado final.

**Sem limite de espera:** com o pagamento fora do ar, a reserva passa dos 10 minutos e o estoque continua preso. É a regra 5 da [conta do estoque](../rules.md): falta de resposta nunca é recusa. O alerta `PedidosParados` avisa quando mais de 50 pedidos ficam em aberto por três minutos.

## Prova

`CaixaTest` monta o que sobra no banco em cada queda: antes de cobrar, depois de cobrar, com a reserva vencida, com o pagamento fora do ar e com réplicas disputando o mesmo pedido. `InboxTest` prova a repetição do passo 4.
