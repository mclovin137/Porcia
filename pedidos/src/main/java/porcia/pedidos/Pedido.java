package porcia.pedidos;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** {@code avisadoEm} é quando o e-mail de confirmação saiu, ou nulo. */
record Pedido(UUID id, Estado estado, List<Item> itens, long freteCentavos, long totalCentavos, Instant validade, Instant criadoEm,
              Instant avisadoEm) {

    record Item(long produtoId, String nome, int quantidade, int precoCentavos) {
    }
}
