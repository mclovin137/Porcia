package porcia.pedidos.frete.rest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import porcia.pedidos.frete.actor.CotarFreteDoCarrinhoActor;
import porcia.pedidos.frete.dto.FormatoDaUf;
import porcia.pedidos.frete.dto.FreteDTO;
import porcia.pedidos.sessao.rest.ComSessao;
import porcia.pedidos.sessao.rest.Sessao;

@Path("/api/frete")
@ComSessao
class FreteREST {

    private final Sessao sessao;
    private final CotarFreteDoCarrinhoActor cotar;

    FreteREST(Sessao sessao, CotarFreteDoCarrinhoActor cotar) {
        this.sessao = sessao;
        this.cotar = cotar;
    }

    @GET
    public FreteDTO cotar(@QueryParam("uf") @NotNull @Pattern(regexp = FormatoDaUf.REGEX) String uf) {
        return cotar.executar(sessao.id(), uf);
    }
}
