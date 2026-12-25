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
import org.jboss.resteasy.reactive.RestResponse;
import porcia.comum.ErroNegocio;

@Path("/api/pedidos")
@ComSessao
class PedidosApi {

    private final Sessao sessao;
    private final Checkout checkout;
    private final Pedidos pedidos;

    PedidosApi(Sessao sessao, Checkout checkout, Pedidos pedidos) {
        this.sessao = sessao;
        this.checkout = checkout;
        this.pedidos = pedidos;
    }

    /** 201 no primeiro envio; 200 com o mesmo pedido quando a chave se repete. */
    @POST
    public RestResponse<Pedido> comprar(@HeaderParam("Idempotency-Key") @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{8,64}") String chave,
                                        @Valid @NotNull Compra compra) {
        Checkout.Resultado r = checkout.comprar(sessao.id(), chave, compra);
        return RestResponse.status(r.novo() ? RestResponse.Status.CREATED : RestResponse.Status.OK, r.pedido());
    }

    @GET
    @Path("/{id}")
    public Pedido ver(@PathParam("id") UUID id) {
        return pedidos.daSessao(id, sessao.id()).orElseThrow(() -> ErroNegocio.naoEncontrado("Pedido"));
    }
}
