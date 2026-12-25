# PRD da etapa 3: Checkout

**Pronto quando:** 500 compras simultâneas de 50 itens: 50 vendidas, sem deadlock nem erro 500.

| # | Task | Situação |
|---|---|---|
| 1 | Reserva condicional na ordem do id | feita |
| 2 | Idempotência | feita |
| 3 | Estados com troca condicional | feita |
| 4 | Conta do estoque como restrição do banco | feita |
| 5 | Total aceito | feita |

**Prova:** CheckoutTest. Com a ordem do id removida, o teste falha por deadlock (40P01), como deveria.
