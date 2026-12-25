package porcia.pedidos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pedidos.frete.dto.FormatoDaUf;

/**
 * O que a pessoa envia no checkout. {@code totalCentavos} é o valor que ela viu e aceitou; os produtos vêm do carrinho da sessão.
 * {@code cenario} escolhe a resposta do pagamento falso, e {@code uf} é o
 * destino, exigido só com o frete ligado.
 */
public record Compra(@NotBlank @Email @Size(max = 200) String email, @Min(1) long totalCentavos, Cenario cenario,
              @Pattern(regexp = FormatoDaUf.REGEX) String uf) {
}
