package porcia.catalogo.produto.dto;

public record ProdutoDTO(long id, String nome, String descricao, int precoCentavos, int pesoGramas, int volumeCm3, String foto, boolean ativo, long versao) {
}
