package porcia.comum.eventos;

/** O catálogo mudou um produto. {@code versao} só cresce: quem recebe fora de ordem ignora a mais velha. */
public record ProdutoAlterado(long produtoId, long versao, String nome, int precoCentavos, int pesoGramas, int volumeCm3, boolean ativo) {
}
