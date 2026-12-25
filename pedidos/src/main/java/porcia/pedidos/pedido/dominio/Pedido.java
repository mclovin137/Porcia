package porcia.pedidos.pedido.dominio;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** {@code avisadoEm} é quando o e-mail de confirmação saiu, ou nulo. */
public record Pedido(UUID id, EstadoDoPedido estado, List<Item> itens, long freteCentavos, long totalCentavos, Instant validade, Instant criadoEm,
                     Instant avisadoEm) {

    /** Preço e nome são os do momento da compra. */
    public record Item(long produtoId, String nome, int quantidade, int precoCentavos) {
    }
}
