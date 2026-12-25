package porcia.pedidos;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

record Pedido(UUID id, Estado estado, List<Item> itens, long totalCentavos, Instant validade, Instant criadoEm) {

    record Item(long produtoId, String nome, int quantidade, int precoCentavos) {
    }
}
