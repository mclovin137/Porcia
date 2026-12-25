package porcia.pedidos.estoque.dto;

import java.util.List;

public record ConferenciaDTO(boolean certo, List<Produto> produtos) {

    public record Produto(long produtoId, int inicial, int disponivel, int reservado, int vendido, long reservadoNosPedidos, long vendidoNosPedidos,
                          boolean certo) {
    }
}
