package porcia.pedidos.carrinho.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import porcia.comum.ErroNegocio;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.carrinho.dto.CarrinhoDTO;
import porcia.pedidos.carrinho.service.CarrinhoService;
import porcia.pedidos.produto.dao.IProdutoCopiaDAO;
import porcia.pedidos.produto.dominio.ProdutoCopia;

@ApplicationScoped
public class DefinirItemActor {

    private final ICarrinhoDAO carrinhos;
    private final IProdutoCopiaDAO produtos;
    private final CarrinhoService service;
    private final ConsultarCarrinhoActor consultar;

    DefinirItemActor(ICarrinhoDAO carrinhos, IProdutoCopiaDAO produtos, CarrinhoService service, ConsultarCarrinhoActor consultar) {
        this.carrinhos = carrinhos;
        this.produtos = produtos;
        this.service = service;
        this.consultar = consultar;
    }

    public CarrinhoDTO executar(String sessao, long produto, int quantidade) {
        ProdutoCopia p = produtos.buscar(List.of(produto)).get(produto);
        if (p == null || !p.ativo()) {
            throw ErroNegocio.naoEncontrado("Produto");
        }
        ItemCarrinho novo = new ItemCarrinho(produto, quantidade, p.precoCentavos());
        List<ItemCarrinho> itens = service.definir(carrinhos.ler(sessao), novo);
        carrinhos.gravar(sessao, novo);
        return consultar.mostrar(itens);
    }
}
