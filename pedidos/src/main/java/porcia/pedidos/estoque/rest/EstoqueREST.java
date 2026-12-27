package porcia.pedidos.estoque.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import java.util.List;
import porcia.comum.Administracao;
import porcia.pedidos.estoque.actor.ConferirEstoqueActor;
import porcia.pedidos.estoque.actor.ConsultarDisponibilidadeActor;
import porcia.pedidos.estoque.actor.DefinirEstoqueActor;
import porcia.pedidos.estoque.dto.ConferenciaDTO;
import porcia.pedidos.estoque.dto.DisponibilidadeDTO;
import porcia.pedidos.estoque.dto.EstoqueInicialDTO;
import porcia.pedidos.estoque.dto.SaldoDoEstoqueDTO;

@Path("/api/v1")
class EstoqueREST {

    private final ConsultarDisponibilidadeActor consultar;
    private final DefinirEstoqueActor definir;
    private final ConferirEstoqueActor conferir;

    EstoqueREST(ConsultarDisponibilidadeActor consultar, DefinirEstoqueActor definir, ConferirEstoqueActor conferir) {
        this.consultar = consultar;
        this.definir = definir;
        this.conferir = conferir;
    }

    /** Produto sem estoque cadastrado não aparece na resposta; a loja o mostra como esgotado. */
    @GET
    @Path("/disponibilidade")
    public DisponibilidadeDTO disponibilidade(@QueryParam("produto") @Size(min = 1, max = 50) List<Long> produtos) {
        return consultar.executar(produtos.stream().distinct().sorted().toList());
    }

    @PUT
    @Path("/admin/estoque/{produto}")
    @Administracao
    public SaldoDoEstoqueDTO definir(@PathParam("produto") long produto, @Valid @NotNull EstoqueInicialDTO corpo) {
        return definir.executar(produto, corpo.inicial());
    }

    @GET
    @Path("/admin/conferencia")
    @Administracao
    public ConferenciaDTO conferir(@QueryParam("depois") @DefaultValue("0") @Min(0) long depois) {
        return conferir.executar(depois);
    }
}
