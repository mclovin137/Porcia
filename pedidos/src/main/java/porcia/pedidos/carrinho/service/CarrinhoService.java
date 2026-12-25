package porcia.pedidos.carrinho.service;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.produto.dominio.ProdutoCopia;

@ApplicationScoped
public class CarrinhoService {

    private static final int PRODUTOS_DIFERENTES = 20;

    /** Troca a quantidade de quem já está e recusa um produto a mais quando o carrinho está cheio. A ordem é a do id. */
    public List<ItemCarrinho> definir(List<ItemCarrinho> atuais, ItemCarrinho novo) {
        List<ItemCarrinho> outros = atuais.stream().filter(i -> i.produtoId() != novo.produtoId()).toList();
        if (outros.size() >= PRODUTOS_DIFERENTES) {
            throw new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "CARRINHO_CHEIO", "O carrinho aceita até " + PRODUTOS_DIFERENTES + " produtos diferentes");
        }
        return Stream.concat(outros.stream(), Stream.of(novo)).sorted(Comparator.comparingLong(ItemCarrinho::produtoId)).toList();
    }

    /** Preço de hoje. Produto que saiu de linha aparece no carrinho, mas não soma. */
    public long total(List<ItemCarrinho> itens, Map<Long, ProdutoCopia> produtos) {
        long total = 0;
        for (ItemCarrinho item : itens) {
            ProdutoCopia p = produtos.get(item.produtoId());
            if (p != null && p.ativo()) {
                total += (long) p.precoCentavos() * item.quantidade();
            }
        }
        return total;
    }
}
