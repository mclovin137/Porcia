package porcia.catalogo.produto.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadastroProdutoDTO(@NotBlank @Size(max = 120) String nome, @Size(max = 1000) String descricao,
                                 @Min(1) @Max(10_000_000) int precoCentavos, @Min(1) @Max(100_000) int pesoGramas,
                                 @Min(1) @Max(1_000_000) int volumeCm3, Boolean ativo) {
}
