package porcia.comum.registro.dominio;

import java.util.UUID;

/**
 * Uma mudança de estado, para conferir depois. {@code correlacao} liga o que aconteceu em serviços diferentes: é o id do pedido numa compra, e o id do
 * evento quando o catálogo avisa pedidos.
 */
public record Registro(Autor quem, String acao, String alvo, String resultado, UUID correlacao) {
}
