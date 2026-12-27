package porcia.catalogo.produto.rest;

import io.smallrye.common.annotation.Blocking;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import org.jboss.resteasy.reactive.RestResponse;
import porcia.catalogo.configuracao.IConfiguracaoDaVitrine;
import porcia.catalogo.produto.actor.ConsultarProdutoActor;
import porcia.catalogo.produto.actor.ListarVitrineActor;
import porcia.catalogo.produto.dto.ItemVitrineDTO;
import porcia.catalogo.produto.dto.PaginaVitrineDTO;
import porcia.catalogo.produto.helper.TextoHelper;

@Path("/api/v1/produtos")
@Blocking
class ProdutoREST {

    private final ListarVitrineActor listar;
    private final ConsultarProdutoActor consultar;
    private final String cacheNoNavegador;

    ProdutoREST(ListarVitrineActor listar, ConsultarProdutoActor consultar, IConfiguracaoDaVitrine configuracao) {
        this.listar = listar;
        this.consultar = consultar;
        this.cacheNoNavegador = "private, max-age=" + configuracao.cacheNavegador().toSeconds();
    }

    @GET
    public RestResponse<PaginaVitrineDTO> listar(@QueryParam("busca") @DefaultValue("") @Size(max = 80) @Pattern(regexp = "\\P{Cntrl}*") String busca,
                                                 @QueryParam("pagina") @DefaultValue("0") @Min(0) @Max(1000) int pagina) {
        return comCache(listar.executar(TextoHelper.normalizar(busca), pagina));
    }

    @GET
    @Path("/{id}")
    public RestResponse<ItemVitrineDTO> consultar(@PathParam("id") long id) {
        return comCache(consultar.executar(id));
    }

    private <T> RestResponse<T> comCache(T corpo) {
        return RestResponse.ResponseBuilder.ok(corpo).header("Cache-Control", cacheNoNavegador).build();
    }
}
