package porcia.pedidos.frete.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.frete.dominio.Frete;
import porcia.pedidos.frete.dto.FreteDTO;

@ApplicationScoped
public class CotarFreteDoCarrinhoActor {

    private final ICarrinhoDAO carrinhos;
    private final CotarFreteActor cotar;

    CotarFreteDoCarrinhoActor(ICarrinhoDAO carrinhos, CotarFreteActor cotar) {
        this.carrinhos = carrinhos;
        this.cotar = cotar;
    }

    public FreteDTO executar(String sessao, String uf) {
        List<ItemCarrinho> itens = carrinhos.ler(sessao);
        if (itens.isEmpty()) {
            throw new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "CARRINHO_VAZIO", "O carrinho está vazio ou venceu");
        }
        Frete f = cotar.executar(sessao, uf, itens);
        return new FreteDTO(f.centavos(), f.prazoDias(), f.transportadora());
    }
}
