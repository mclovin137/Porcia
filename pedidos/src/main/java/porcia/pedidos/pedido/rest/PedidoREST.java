package porcia.pedidos.pedido.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import java.util.UUID;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.jboss.resteasy.reactive.RestResponse;
import porcia.pedidos.pedido.actor.ComprarActor;
import porcia.pedidos.pedido.actor.ConsultarPedidoActor;
import porcia.pedidos.pedido.dto.CompraDTO;
import porcia.pedidos.pedido.dto.PedidoDTO;
import porcia.pedidos.comum.sessao.ComSessao;
import porcia.pedidos.comum.sessao.Sessao;

@Path("/api/v1/pedidos")
@ComSessao
class PedidoREST {

    private final Sessao sessao;
    private final ComprarActor comprar;
    private final ConsultarPedidoActor consultar;

    PedidoREST(Sessao sessao, ComprarActor comprar, ConsultarPedidoActor consultar) {
        this.sessao = sessao;
        this.comprar = comprar;
        this.consultar = consultar;
    }

    /** 201 no primeiro envio; 200 com o mesmo pedido quando a chave se repete. */
    @POST
    @APIResponse(responseCode = "201", description = "Pedido criado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PedidoDTO.class)))
    @APIResponse(responseCode = "200", description = "A chave já tinha este pedido",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PedidoDTO.class)))
    public RestResponse<PedidoDTO> comprar(@HeaderParam("Idempotency-Key") @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{8,64}") String chave,
                                           @Valid @NotNull CompraDTO compra) {
        ComprarActor.Resultado r = comprar.executar(sessao.visitante(), sessao.id(), chave, compra);
        return RestResponse.status(r.novo() ? RestResponse.Status.CREATED : RestResponse.Status.OK, r.pedido());
    }

    @GET
    @Path("/{id}")
    public PedidoDTO ver(@PathParam("id") UUID id) {
        return consultar.executar(sessao.id(), id);
    }
}
