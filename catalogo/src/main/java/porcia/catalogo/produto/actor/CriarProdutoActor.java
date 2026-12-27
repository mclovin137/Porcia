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
import porcia.comum.evento.dto.EventoDTO;
import porcia.comum.registro.dao.IRegistroDAO;
import porcia.comum.registro.dominio.Autor;
import porcia.comum.registro.dominio.Registro;

/** Toda mudança que interessa a pedidos sai pela outbox, na mesma transação. O cache só é esquecido depois que ela termina. */
@ApplicationScoped
public class CriarProdutoActor {

    private final IProdutoDAO produtos;
    private final IOutboxDAO outbox;
    private final IRegistroDAO registros;
    private final ProdutoBuilder builder;
    private final EventoBuilder eventos;
    private final ListarVitrineActor vitrine;

    CriarProdutoActor(IProdutoDAO produtos, IOutboxDAO outbox, IRegistroDAO registros, ProdutoBuilder builder, EventoBuilder eventos,
            ListarVitrineActor vitrine) {
        this.produtos = produtos;
        this.outbox = outbox;
        this.registros = registros;
        this.builder = builder;
        this.eventos = eventos;
        this.vitrine = vitrine;
    }

    public ProdutoDTO executar(CadastroProdutoDTO cadastro) {
        Produto gravado = QuarkusTransaction.joiningExisting().call(() -> {
            Produto p = produtos.criar(builder.dados(cadastro));
            EventoDTO evento = eventos.montar(builder.evento(p));
            outbox.gravar(evento);
            registros.incluir(new Registro(Autor.ADMINISTRACAO, "PRODUTO_CRIADO", "produto " + p.id(), "versão " + p.versao(), evento.id()));
            return p;
        });
        vitrine.esquecer();
        return builder.resposta(gravado);
    }
}
