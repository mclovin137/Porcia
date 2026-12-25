package porcia.pedidos.carrinho.dominio;

/** {@code precoCentavos} é o preço que a pessoa viu ao colocar o produto no carrinho. */
public record ItemCarrinho(long produtoId, int quantidade, int precoCentavos) {
}
