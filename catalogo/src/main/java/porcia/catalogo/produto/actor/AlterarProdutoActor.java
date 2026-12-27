package porcia.catalogo.produto.actor;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.catalogo.produto.builder.ProdutoBuilder;
import porcia.catalogo.produto.dao.IProdutoDAO;
import porcia.catalogo.produto.dominio.Produto;
import porcia.catalogo.produto.dto.CadastroProdutoDTO;
import porcia.catalogo.produto.dto.ProdutoDTO;
import porcia.comum.evento.builder.EventoBuilder;
import porcia.comum.evento.dao.IOutboxDAO;

/** Como na criação, o aviso a pedidos sai na mesma transação e o cache é esquecido depois dela. */
@ApplicationScoped
public class AlterarProdutoActor {

    private final IProdutoDAO produtos;
    private final IOutboxDAO outbox;
    private final ProdutoBuilder builder;
    private final EventoBuilder eventos;
    private final ListarVitrineActor vitrine;

    AlterarProdutoActor(IProdutoDAO produtos, IOutboxDAO outbox, ProdutoBuilder builder, EventoBuilder eventos, ListarVitrineActor vitrine) {
        this.produtos = produtos;
        this.outbox = outbox;
        this.builder = builder;
        this.eventos = eventos;
        this.vitrine = vitrine;
    }

    public ProdutoDTO executar(long id, CadastroProdutoDTO cadastro) {
        Produto gravado = QuarkusTransaction.joiningExisting().call(() -> {
            Produto p = produtos.alterar(id, builder.dados(cadastro));
            outbox.gravar(eventos.montar(builder.evento(p)));
            return p;
        });
        vitrine.esquecer();
        return builder.resposta(gravado);
    }
}
