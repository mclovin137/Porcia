package porcia.pedidos.carrinho.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record QuantidadeDTO(@Min(1) @Max(10) int quantidade) {
}
