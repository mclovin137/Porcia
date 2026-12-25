package porcia.catalogo;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;
import porcia.comum.evento.builder.EventoBuilder;
import porcia.comum.evento.dao.OutboxDAO;

/** Dono do produto e do preço. Toda mudança que interessa a pedidos sai pela outbox, na mesma transação. */
@ApplicationScoped
class Produtos {

    private final Banco banco;
    private final EventoBuilder eventos;
    private final OutboxDAO outbox;

    Produtos(Banco banco, EventoBuilder eventos, OutboxDAO outbox) {
        this.banco = banco;
        this.eventos = eventos;
        this.outbox = outbox;
    }

    /** Uma linha além do limite diz se há próxima página sem contar a tabela. */
    List<Produto> ativos(String termo, int pular, int limite) {
        return banco.listar("select " + Produto.COLUNAS + " from produto where ativo and busca like ? order by nome, id limit ? offset ?",
                Produto::ler, Texto.paraLike(termo), limite + 1, pular);
    }

    Optional<Produto> ativo(long id) {
        return banco.buscar("select " + Produto.COLUNAS + " from produto where ativo and id = ?", Produto::ler, id);
    }

    @Transactional
    Produto criar(Cadastro c) {
        return avisar(banco.buscar("""
                insert into produto (nome, descricao, busca, preco_centavos, peso_gramas, volume_cm3, ativo) values (?, ?, ?, ?, ?, ?, ?)
                returning\s""" + Produto.COLUNAS, Produto::ler, c.nome(), c.descricaoOuVazia(), c.busca(), c.precoCentavos(), c.pesoGramas(),
                c.volumeCm3(), c.ativoOuSim()));
    }

    @Transactional
    Produto alterar(long id, Cadastro c) {
        return avisar(banco.buscar("""
                update produto set nome = ?, descricao = ?, busca = ?, preco_centavos = ?, peso_gramas = ?, volume_cm3 = ?, ativo = ?,
                       versao = versao + 1, alterado_em = now()
                 where id = ? returning\s""" + Produto.COLUNAS, Produto::ler, c.nome(), c.descricaoOuVazia(), c.busca(), c.precoCentavos(),
                c.pesoGramas(), c.volumeCm3(), c.ativoOuSim(), id));
    }

    /** A foto não interessa a pedidos: não muda a versão nem gera evento. */
    void trocarFoto(long id, String chave) {
        if (banco.executar("update produto set foto = ?, alterado_em = now() where id = ?", chave, id) == 0) {
            throw ErroNegocio.naoEncontrado("Produto");
        }
    }

    boolean existe(long id) {
        return banco.buscar("select 1 from produto where id = ?", r -> true, id).isPresent();
    }

    private Produto avisar(Optional<Produto> mudado) {
        Produto p = mudado.orElseThrow(() -> ErroNegocio.naoEncontrado("Produto"));
        outbox.gravar(eventos.montar(p.evento()));
        return p;
    }
}
