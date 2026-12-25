package porcia.pedidos.estoque.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record EstoqueInicialDTO(@Min(0) @Max(1_000_000) int inicial) {
}
