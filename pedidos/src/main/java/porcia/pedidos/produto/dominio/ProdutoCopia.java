package porcia.pedidos.produto.dominio;

/** O que pedidos sabe sobre um produto. A {@code versao} vem do catálogo e só cresce. */
public record ProdutoCopia(long id, long versao, String nome, int precoCentavos, int pesoGramas, int volumeCm3, boolean ativo) {
}
