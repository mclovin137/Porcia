package porcia.pedidos.carrinho.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import porcia.pedidos.carrinho.actor.ConsultarCarrinhoActor;
import porcia.pedidos.carrinho.actor.DefinirItemActor;
import porcia.pedidos.carrinho.actor.RemoverItemActor;
import porcia.pedidos.carrinho.dto.CarrinhoDTO;
import porcia.pedidos.carrinho.dto.QuantidadeDTO;
import porcia.pedidos.comum.sessao.ComSessao;
import porcia.pedidos.comum.sessao.Sessao;

@Path("/api/v1/carrinho")
@ComSessao
class CarrinhoREST {

    private final Sessao sessao;
    private final ConsultarCarrinhoActor consultar;
    private final DefinirItemActor definir;
    private final RemoverItemActor remover;

    CarrinhoREST(Sessao sessao, ConsultarCarrinhoActor consultar, DefinirItemActor definir, RemoverItemActor remover) {
        this.sessao = sessao;
        this.consultar = consultar;
        this.definir = definir;
        this.remover = remover;
    }

    @GET
    public CarrinhoDTO ver() {
        return consultar.executar(sessao.id());
    }

    @PUT
    @Path("/itens/{produto}")
    public CarrinhoDTO definir(@PathParam("produto") long produto, @Valid @NotNull QuantidadeDTO corpo) {
        return definir.executar(sessao.id(), produto, corpo.quantidade());
    }

    @DELETE
    @Path("/itens/{produto}")
    public CarrinhoDTO remover(@PathParam("produto") long produto) {
        return remover.executar(sessao.id(), produto);
    }
}
