package porcia.pedidos.carrinho.dto;

import java.util.List;

/** {@code totalCentavos} é sem frete. */
public record CarrinhoDTO(List<LinhaDoCarrinhoDTO> itens, long totalCentavos, boolean pedeFrete) {
}
