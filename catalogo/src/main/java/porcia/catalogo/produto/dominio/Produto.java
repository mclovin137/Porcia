package porcia.catalogo.produto.dominio;

/** {@code foto} é a chave no armazém, nunca um endereço. */
public record Produto(long id, String nome, String descricao, int precoCentavos, int pesoGramas, int volumeCm3, String foto, boolean ativo, long versao) {
}
