package porcia.catalogo.produto.dto;

/** {@code foto} é um endereço pronto para o navegador, ou nulo. */
public record ItemVitrineDTO(long id, String nome, String descricao, int precoCentavos, String foto) {
}
