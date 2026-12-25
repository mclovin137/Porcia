package porcia.pedidos.estoque.dominio;

/** O saldo de um produto ao lado do que os pedidos dizem ter reservado e comprado. */
public record ConferenciaDoEstoque(SaldoDoEstoque saldo, long reservadoNosPedidos, long vendidoNosPedidos, boolean certo) {
}
