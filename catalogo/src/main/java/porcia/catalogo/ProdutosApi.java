package porcia.catalogo;

import io.smallrye.common.annotation.Blocking;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import org.jboss.resteasy.reactive.RestResponse;
import porcia.comum.ErroNegocio;

@Path("/api/produtos")
@Blocking
class ProdutosApi {

    private final Vitrine vitrine;
    private final Produtos produtos;

    ProdutosApi(Vitrine vitrine, Produtos produtos) {
        this.vitrine = vitrine;
        this.produtos = produtos;
    }

    @GET
    public RestResponse<Vitrine.Pagina> listar(@QueryParam("busca") @DefaultValue("") @Size(max = 80) String busca,
                                        @QueryParam("pagina") @DefaultValue("0") @Min(0) @Max(1000) int pagina) {
        return comCache(vitrine.pagina(Texto.normalizar(busca), pagina));
    }

    @GET
    @Path("/{id}")
    public RestResponse<Vitrine.Item> um(@PathParam("id") long id) {
        return comCache(vitrine.item(produtos.ativo(id).orElseThrow(() -> ErroNegocio.naoEncontrado("Produto"))));
    }

    private <T> RestResponse<T> comCache(T corpo) {
        return RestResponse.ResponseBuilder.ok(corpo).header("Cache-Control", "private, max-age=" + vitrine.cacheNavegadorSegundos()).build();
    }
}
