package porcia.pedidos.estoque.dto;

import java.util.List;

/** {@code certo} vale para a loja inteira. {@code proximo} é o valor de {@code depois} que traz a página seguinte, ou nulo na última. */
public record ConferenciaDTO(boolean certo, List<Produto> produtos, Long proximo) {

    public record Produto(long produtoId, int inicial, int disponivel, int reservado, int vendido, long reservadoNosPedidos, long vendidoNosPedidos,
                          boolean certo) {
    }
}
