package porcia.catalogo.produto.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import porcia.catalogo.produto.dominio.DadosDoProduto;
import porcia.catalogo.produto.dominio.Produto;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;

@ApplicationScoped
public class ProdutoDAO {

    private static final String COLUNAS = "id, nome, descricao, preco_centavos, peso_gramas, volume_cm3, foto, ativo, versao";

    private final Banco banco;

    ProdutoDAO(Banco banco) {
        this.banco = banco;
    }

    /** {@code padrao} já vem com os curingas digitados neutralizados. */
    public List<Produto> listarAtivos(String padrao, int pular, int limite) {
        return banco.listar("select " + COLUNAS + " from produto where ativo and busca like ? order by nome, id limit ? offset ?", ProdutoDAO::ler, padrao,
                limite, pular);
    }

    public Optional<Produto> buscarAtivo(long id) {
        return banco.buscar("select " + COLUNAS + " from produto where ativo and id = ?", ProdutoDAO::ler, id);
    }

    public Produto criar(DadosDoProduto d) {
        return banco.buscar("""
                insert into produto (nome, descricao, busca, preco_centavos, peso_gramas, volume_cm3, ativo) values (?, ?, ?, ?, ?, ?, ?)
                returning\s""" + COLUNAS, ProdutoDAO::ler, d.nome(), d.descricao(), d.busca(), d.precoCentavos(), d.pesoGramas(), d.volumeCm3(),
                d.ativo()).orElseThrow();
    }

    public Produto alterar(long id, DadosDoProduto d) {
        return banco.buscar("""
                update produto set nome = ?, descricao = ?, busca = ?, preco_centavos = ?, peso_gramas = ?, volume_cm3 = ?, ativo = ?,
                       versao = versao + 1, alterado_em = now()
                 where id = ? returning\s""" + COLUNAS, ProdutoDAO::ler, d.nome(), d.descricao(), d.busca(), d.precoCentavos(), d.pesoGramas(),
                d.volumeCm3(), d.ativo(), id).orElseThrow(ProdutoDAO::inexistente);
    }

    /** A foto não interessa a pedidos: não muda a versão. */
    public void trocarFoto(long id, String chave) {
        if (banco.executar("update produto set foto = ?, alterado_em = now() where id = ?", chave, id) == 0) {
            throw inexistente();
        }
    }

    public boolean existe(long id) {
        return banco.buscar("select 1 from produto where id = ?", r -> true, id).isPresent();
    }

    private static ErroNegocio inexistente() {
        return ErroNegocio.naoEncontrado("Produto");
    }

    private static Produto ler(ResultSet r) throws SQLException {
        return new Produto(r.getLong(1), r.getString(2), r.getString(3), r.getInt(4), r.getInt(5), r.getInt(6), r.getString(7), r.getBoolean(8),
                r.getLong(9));
    }
}
