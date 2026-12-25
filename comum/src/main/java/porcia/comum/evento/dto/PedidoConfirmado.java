package porcia.comum.evento.dto;

import java.util.UUID;

/** Sem e-mail nem itens: dado pessoal não entra em evento. Quem avisa o cliente lê o pedido pelo id. */
public record PedidoConfirmado(UUID pedidoId) {
}
