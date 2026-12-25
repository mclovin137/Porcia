package porcia.pedidos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import java.util.List;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.sessao.rest.ComSessao;
import porcia.pedidos.sessao.rest.Sessao;

@Path("/api/frete")
@ComSessao
class FreteApi {

    private final Sessao sessao;
    private final Carrinhos carrinhos;
    private final Fretes fretes;

    FreteApi(Sessao sessao, Carrinhos carrinhos, Fretes fretes) {
        this.sessao = sessao;
        this.carrinhos = carrinhos;
        this.fretes = fretes;
    }

    @GET
    public Frete cotar(@QueryParam("uf") @NotNull @Pattern(regexp = Compra.UF) String uf) {
        List<ItemCarrinho> itens = carrinhos.ler(sessao.id());
        if (itens.isEmpty()) {
            throw new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "CARRINHO_VAZIO", "O carrinho está vazio ou venceu");
        }
        return fretes.cotar(sessao.id(), uf, itens);
    }
}
