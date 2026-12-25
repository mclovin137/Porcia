package porcia.pedidos.pedido.dominio;

import java.util.UUID;
import porcia.pagamento.cobranca.dominio.Cenario;

/** O que é preciso para cobrar. {@code vencido} diz que a reserva passou do prazo. */
public record PedidoEmAberto(UUID id, long totalCentavos, Cenario cenario, boolean vencido) {
}
