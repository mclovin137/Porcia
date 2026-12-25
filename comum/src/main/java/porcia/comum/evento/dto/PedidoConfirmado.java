package porcia.comum.evento.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

/** Sem e-mail nem itens: dado pessoal não entra em evento. Quem avisa o cliente lê o pedido pelo id. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PedidoConfirmado(UUID pedidoId) {
}
