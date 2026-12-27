package porcia.pagamento.cobranca.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import java.util.UUID;
import porcia.pagamento.cobranca.actor.CancelarCobrancaActor;
import porcia.pagamento.cobranca.actor.CobrarActor;
import porcia.pagamento.cobranca.dto.PedidoDeCobrancaDTO;
import porcia.pagamento.cobranca.dto.SituacaoDaCobrancaDTO;

/** Só pedidos chama este serviço; a política de rede do cluster barra o resto. */
@Path("/api/v1/cobrancas/{pedido}")
class CobrancaREST {

    private final CobrarActor cobrar;
    private final CancelarCobrancaActor cancelar;

    CobrancaREST(CobrarActor cobrar, CancelarCobrancaActor cancelar) {
        this.cobrar = cobrar;
        this.cancelar = cancelar;
    }

    @POST
    public SituacaoDaCobrancaDTO cobrar(@PathParam("pedido") UUID pedido, @Valid @NotNull PedidoDeCobrancaDTO cobranca) {
        return new SituacaoDaCobrancaDTO(cobrar.executar(pedido, cobranca.valorCentavos(), cobranca.cenario()));
    }

    @POST
    @Path("/cancelamento")
    public SituacaoDaCobrancaDTO cancelar(@PathParam("pedido") UUID pedido) {
        return new SituacaoDaCobrancaDTO(cancelar.executar(pedido));
    }
}
