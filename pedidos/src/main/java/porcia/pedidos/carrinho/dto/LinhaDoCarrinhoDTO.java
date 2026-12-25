package porcia.pedidos.carrinho.dto;

/** {@code precoAnterior} só vem quando o preço mudou desde que o produto entrou no carrinho. */
public record LinhaDoCarrinhoDTO(long produtoId, String nome, int quantidade, int precoCentavos, Integer precoAnterior, boolean aVenda) {
}
