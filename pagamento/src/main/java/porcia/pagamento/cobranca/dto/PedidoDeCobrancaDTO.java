package porcia.pagamento.cobranca.dto;

import jakarta.validation.constraints.Min;
import porcia.pagamento.cobranca.dominio.Cenario;

public record PedidoDeCobrancaDTO(@Min(1) long valorCentavos, Cenario cenario) {
}
