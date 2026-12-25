package porcia.catalogo.produto.actor;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.catalogo.produto.builder.ProdutoBuilder;
import porcia.catalogo.produto.dao.ProdutoDAO;
import porcia.catalogo.produto.dominio.Produto;
import porcia.catalogo.produto.dto.CadastroProdutoDTO;
import porcia.catalogo.produto.dto.ProdutoDTO;
import porcia.comum.evento.builder.EventoBuilder;
import porcia.comum.evento.dao.OutboxDAO;

/** Toda mudança que interessa a pedidos sai pela outbox, na mesma transação. O cache só é esquecido depois que ela termina. */
@ApplicationScoped
public class CriarProdutoActor {

    private final ProdutoDAO produtos;
    private final OutboxDAO outbox;
    private final ProdutoBuilder builder;
    private final EventoBuilder eventos;
    private final ListarVitrineActor vitrine;

    CriarProdutoActor(ProdutoDAO produtos, OutboxDAO outbox, ProdutoBuilder builder, EventoBuilder eventos, ListarVitrineActor vitrine) {
        this.produtos = produtos;
        this.outbox = outbox;
        this.builder = builder;
        this.eventos = eventos;
        this.vitrine = vitrine;
    }

    public ProdutoDTO executar(CadastroProdutoDTO cadastro) {
        Produto gravado = QuarkusTransaction.joiningExisting().call(() -> {
            Produto p = produtos.criar(builder.dados(cadastro));
            outbox.gravar(eventos.montar(builder.evento(p)));
            return p;
        });
        vitrine.esquecer();
        return builder.resposta(gravado);
    }
}
