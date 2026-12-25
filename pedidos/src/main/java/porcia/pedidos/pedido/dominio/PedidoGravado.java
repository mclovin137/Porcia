package porcia.pedidos.pedido.dominio;

/** Um pedido e o resumo do que foi pedido com aquela chave. */
public record PedidoGravado(Pedido pedido, String resumo) {
}
