package porcia.pagamento.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import java.util.UUID;
import porcia.pagamento.Cenario;
import porcia.pagamento.Cobrancas;
import porcia.pagamento.Situacao;

/** Só pedidos chama este serviço; a política de rede do cluster barra o resto. */
@Path("/cobrancas/{pedido}")
class CobrancasApi {

    record Cobranca(@Min(1) long valorCentavos, Cenario cenario) {
    }

    record Resposta(Situacao situacao) {
    }

    private final Cobrancas cobrancas;

    CobrancasApi(Cobrancas cobrancas) {
        this.cobrancas = cobrancas;
    }

    @POST
    public Resposta cobrar(@PathParam("pedido") UUID pedido, @Valid @NotNull Cobranca c) {
        return new Resposta(cobrancas.cobrar(pedido, c.valorCentavos(), c.cenario()));
    }

    @POST
    @Path("/cancelamento")
    public Resposta cancelar(@PathParam("pedido") UUID pedido) {
        return new Resposta(cobrancas.cancelar(pedido));
    }
}
