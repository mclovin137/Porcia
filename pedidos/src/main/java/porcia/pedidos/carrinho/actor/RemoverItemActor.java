package porcia.pedidos.carrinho.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dto.CarrinhoDTO;

@ApplicationScoped
public class RemoverItemActor {

    private final ICarrinhoDAO carrinhos;
    private final ConsultarCarrinhoActor consultar;

    RemoverItemActor(ICarrinhoDAO carrinhos, ConsultarCarrinhoActor consultar) {
        this.carrinhos = carrinhos;
        this.consultar = consultar;
    }

    public CarrinhoDTO executar(String sessao, long produto) {
        carrinhos.remover(sessao, List.of(produto));
        return consultar.executar(sessao);
    }
}
