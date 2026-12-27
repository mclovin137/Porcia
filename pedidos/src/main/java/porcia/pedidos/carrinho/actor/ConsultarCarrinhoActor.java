package porcia.pedidos.carrinho.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import porcia.pedidos.carrinho.builder.CarrinhoBuilder;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.carrinho.dto.CarrinhoDTO;
import porcia.pedidos.carrinho.service.CarrinhoService;
import porcia.pedidos.frete.service.FreteService;
import porcia.pedidos.produto.dao.IProdutoCopiaDAO;
import porcia.pedidos.produto.dominio.ProdutoCopia;

@ApplicationScoped
public class ConsultarCarrinhoActor {

    private final ICarrinhoDAO carrinhos;
    private final IProdutoCopiaDAO produtos;
    private final CarrinhoService service;
    private final FreteService frete;
    private final CarrinhoBuilder builder;

    ConsultarCarrinhoActor(ICarrinhoDAO carrinhos, IProdutoCopiaDAO produtos, CarrinhoService service, FreteService frete, CarrinhoBuilder builder) {
        this.carrinhos = carrinhos;
        this.produtos = produtos;
        this.service = service;
        this.frete = frete;
        this.builder = builder;
    }

    public CarrinhoDTO executar(String sessao) {
        return mostrar(carrinhos.ler(sessao));
    }

    /** Para quem acabou de mudar o carrinho e já tem os itens em mãos. */
    CarrinhoDTO mostrar(List<ItemCarrinho> itens) {
        Map<Long, ProdutoCopia> conhecidos = produtos.buscar(itens.stream().map(ItemCarrinho::produtoId).toList());
        return builder.resposta(itens, conhecidos, service.total(itens, conhecidos), frete.ligado());
    }
}
