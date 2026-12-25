package porcia.pedidos.pedido.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import porcia.pedidos.pedido.dominio.EstadoDoPedido;

public record PedidoDTO(UUID id, EstadoDoPedido estado, List<Item> itens, long freteCentavos, long totalCentavos, Instant validade, Instant criadoEm,
                        Instant avisadoEm) {

    public record Item(long produtoId, String nome, int quantidade, int precoCentavos) {
    }
}
