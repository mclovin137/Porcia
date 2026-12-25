package porcia.pedidos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.resteasy.reactive.RestResponse;
import porcia.comum.ErroNegocio;
import porcia.pedidos.pedido.actor.ComprarActor;
import porcia.pedidos.pedido.actor.ReservarPedidoActor;
import porcia.pedidos.sessao.rest.ComSessao;
import porcia.pedidos.sessao.rest.Sessao;

@Path("/api/pedidos")
@ComSessao
class PedidosApi {

    private final Sessao sessao;
    private final ComprarActor comprar;
    private final Pedidos pedidos;
    private final boolean simulacao;

    PedidosApi(Sessao sessao, ComprarActor comprar, Pedidos pedidos, @ConfigProperty(name = "porcia.pagamento.simulacao") boolean simulacao) {
        this.sessao = sessao;
        this.comprar = comprar;
        this.pedidos = pedidos;
        this.simulacao = simulacao;
    }

    /** 201 no primeiro envio; 200 com o mesmo pedido quando a chave se repete. */
    @POST
    public RestResponse<Pedido> comprar(@HeaderParam("Idempotency-Key") @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{8,64}") String chave,
                                        @Valid @NotNull Compra compra) {
        Compra aceita = simulacao ? compra : new Compra(compra.email(), compra.totalCentavos(), null, compra.uf());
        ReservarPedidoActor.Resultado r = comprar.executar(sessao.id(), chave, aceita);
        return RestResponse.status(r.novo() ? RestResponse.Status.CREATED : RestResponse.Status.OK, r.pedido());
    }

    @GET
    @Path("/{id}")
    public Pedido ver(@PathParam("id") UUID id) {
        return pedidos.daSessao(id, sessao.id()).orElseThrow(() -> ErroNegocio.naoEncontrado("Pedido"));
    }
}
