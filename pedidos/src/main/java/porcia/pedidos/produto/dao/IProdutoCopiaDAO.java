package porcia.pedidos.produto.dao;

import java.util.Collection;
import java.util.Map;
import porcia.pedidos.produto.dominio.ProdutoCopia;

public interface IProdutoCopiaDAO {

    /** Versão repetida ou atrasada não muda nada. */
    void gravarSeMaisNova(ProdutoCopia p);

    Map<Long, ProdutoCopia> buscar(Collection<Long> ids);
}
