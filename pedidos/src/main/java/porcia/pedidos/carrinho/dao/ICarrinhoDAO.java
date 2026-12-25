package porcia.pedidos.carrinho.dao;

import java.util.Collection;
import java.util.List;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;

/** Carrinho por sessão. Cada item vale 24 horas desde a última mudança; vencido nunca aparece, mesmo que ainda não tenha sido apagado. */
public interface ICarrinhoDAO {

    /** Em ordem do id do produto. */
    List<ItemCarrinho> ler(String sessao);

    void gravar(String sessao, ItemCarrinho item);

    void remover(String sessao, Collection<Long> produtos);

    void apagarVencidos();
}
