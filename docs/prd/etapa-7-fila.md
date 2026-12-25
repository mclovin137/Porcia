# PRD da etapa 7: fila de entrada

**Problema.** Num pico, todas as compras chegam juntas ao banco. Quem não consegue recebe demora ou erro, sem saber se vale esperar.

**Entrega.** Com `porcia.fila.ativa=true`, o checkout só aceita quem recebeu a vez. A página mostra a posição, espera e compra sozinha.

| Regra | Como é provada |
|---|---|
| Ordem de chegada, e perguntar de novo não muda o lugar | `ExtensoesTest.filaAtendeNaOrdemENoRitmo` |
| Tempo parado não acumula vagas | `tempoParadoNaoAcumulaVagas` |
| Uma vez vale uma compra; repetir a mesma compra não pede outra | `semAVezNaoCompraEUmaVezValeUmaCompra` |
| Vez não usada em 5 minutos volta para o fim | `passeVencidoVoltaParaOFim` |

**Ligar no cluster:** `--set pedidos.fila.ativa=true --set pedidos.fila.porSegundo=50`.

**Limite:** a fila é por sessão anônima. Quem abre várias sessões ocupa vários lugares; impedir isso exigiria identificar pessoas, que está fora do escopo.
