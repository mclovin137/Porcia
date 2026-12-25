package porcia.pedidos.pedido.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pedidos.frete.dto.FormatoDaUf;

/** Os produtos vêm do carrinho da sessão, nunca daqui. {@code cenario} escolhe a resposta do pagamento falso. */
public record CompraDTO(@NotBlank @Email @Size(max = 200) String email, @Min(1) long totalCentavos, Cenario cenario,
                        @Pattern(regexp = FormatoDaUf.REGEX) String uf) {
}
