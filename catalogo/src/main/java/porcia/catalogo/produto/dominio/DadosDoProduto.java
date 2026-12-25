package porcia.catalogo.produto.dominio;

/** O que a administração define num produto. {@code busca} é o texto já normalizado em que a vitrine procura. */
public record DadosDoProduto(String nome, String descricao, String busca, int precoCentavos, int pesoGramas, int volumeCm3, boolean ativo) {
}
