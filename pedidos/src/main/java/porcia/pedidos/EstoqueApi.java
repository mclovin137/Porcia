package porcia.pedidos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import java.util.List;
import java.util.Map;
import porcia.comum.Administracao;

@Path("/api")
class EstoqueApi {

    record Inicial(@Min(0) @Max(1_000_000) int inicial) {
    }

    record Conferencia(boolean certo, List<Estoque.Conferencia> produtos) {
    }

    private final Estoque estoque;

    EstoqueApi(Estoque estoque) {
        this.estoque = estoque;
    }

    /** Produto sem estoque cadastrado não aparece na resposta; a loja o mostra como esgotado. */
    @GET
    @Path("/disponibilidade")
    public Map<Long, Estoque.Faixa> disponibilidade(@QueryParam("produto") @Size(min = 1, max = 50) List<Long> produtos) {
        return estoque.faixas(produtos.stream().distinct().sorted().toList());
    }

    @PUT
    @Path("/admin/estoque/{produto}")
    @Administracao
    public Estoque.Linha definir(@PathParam("produto") long produto, @Valid @NotNull Inicial corpo) {
        return estoque.definirInicial(produto, corpo.inicial());
    }

    /** Confere o estoque contra os pedidos. Roda no fim de todo teste de carga. */
    @GET
    @Path("/admin/conferencia")
    @Administracao
    public Conferencia conferir() {
        List<Estoque.Conferencia> linhas = estoque.conferir();
        return new Conferencia(linhas.stream().allMatch(Estoque.Conferencia::certo), linhas);
    }
}
