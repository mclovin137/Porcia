package porcia.pedidos.produto.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.evento.dto.ProdutoAlterado;
import porcia.pedidos.produto.builder.ProdutoCopiaBuilder;
import porcia.pedidos.produto.dao.IProdutoCopiaDAO;

@ApplicationScoped
public class AtualizarCopiaActor {

    private final IProdutoCopiaDAO produtos;
    private final ProdutoCopiaBuilder builder;

    AtualizarCopiaActor(IProdutoCopiaDAO produtos, ProdutoCopiaBuilder builder) {
        this.produtos = produtos;
        this.builder = builder;
    }

    public void executar(ProdutoAlterado evento) {
        produtos.gravarSeMaisNova(builder.montar(evento));
    }
}
