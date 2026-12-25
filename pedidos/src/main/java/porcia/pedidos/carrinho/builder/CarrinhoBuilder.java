package porcia.pedidos.carrinho.builder;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.carrinho.dto.CarrinhoDTO;
import porcia.pedidos.carrinho.dto.LinhaDoCarrinhoDTO;
import porcia.pedidos.produto.dominio.ProdutoCopia;

@ApplicationScoped
public class CarrinhoBuilder {

    public CarrinhoDTO resposta(List<ItemCarrinho> itens, Map<Long, ProdutoCopia> produtos, long total, boolean pedeFrete) {
        return new CarrinhoDTO(itens.stream().filter(i -> produtos.containsKey(i.produtoId())).map(i -> linha(i, produtos.get(i.produtoId()))).toList(),
                total, pedeFrete);
    }

    private static LinhaDoCarrinhoDTO linha(ItemCarrinho i, ProdutoCopia p) {
        Integer anterior = p.precoCentavos() == i.precoCentavos() ? null : i.precoCentavos();
        return new LinhaDoCarrinhoDTO(p.id(), p.nome(), i.quantidade(), p.precoCentavos(), anterior, p.ativo());
    }
}
