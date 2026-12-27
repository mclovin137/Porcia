package porcia.pedidos.frete.rest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import porcia.pedidos.frete.actor.CotarFreteDoCarrinhoActor;
import porcia.pedidos.frete.helper.UfHelper;
import porcia.pedidos.frete.dto.FreteDTO;
import porcia.pedidos.comum.sessao.ComSessao;
import porcia.pedidos.comum.sessao.Sessao;

@Path("/api/v1/frete")
@ComSessao
class FreteREST {

    private final Sessao sessao;
    private final CotarFreteDoCarrinhoActor cotar;

    FreteREST(Sessao sessao, CotarFreteDoCarrinhoActor cotar) {
        this.sessao = sessao;
        this.cotar = cotar;
    }

    @GET
    public FreteDTO cotar(@QueryParam("uf") @NotNull @Pattern(regexp = UfHelper.REGEX) String uf) {
        return cotar.executar(sessao.id(), uf);
    }
}
