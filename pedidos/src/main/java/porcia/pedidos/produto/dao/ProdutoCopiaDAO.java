package porcia.pedidos.produto.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import porcia.comum.Banco;
import porcia.pedidos.produto.dominio.ProdutoCopia;

/** PedidoDAO nunca consulta o catálogo: se ele cair, a venda continua com esta cópia. */
@ApplicationScoped
public class ProdutoCopiaDAO implements IProdutoCopiaDAO {

    private final Banco banco;

    ProdutoCopiaDAO(Banco banco) {
        this.banco = banco;
    }

    @Override
    public void gravarSeMaisNova(ProdutoCopia p) {
        banco.executar("""
                insert into produto (id, nome, preco_centavos, peso_gramas, volume_cm3, ativo, versao) values (?, ?, ?, ?, ?, ?, ?)
                on conflict (id) do update
                   set nome = excluded.nome, preco_centavos = excluded.preco_centavos, peso_gramas = excluded.peso_gramas,
                       volume_cm3 = excluded.volume_cm3, ativo = excluded.ativo, versao = excluded.versao
                 where produto.versao < excluded.versao""",
                p.id(), p.nome(), p.precoCentavos(), p.pesoGramas(), p.volumeCm3(), p.ativo(), p.versao());
    }

    @Override
    public Map<Long, ProdutoCopia> buscar(Collection<Long> ids) {
        return banco.listar("select id, versao, nome, preco_centavos, peso_gramas, volume_cm3, ativo from produto where id = any (?)", ProdutoCopiaDAO::ler,
                (Object) ids.stream().mapToLong(Long::longValue).toArray()).stream().collect(Collectors.toMap(ProdutoCopia::id, Function.identity()));
    }

    private static ProdutoCopia ler(ResultSet r) throws SQLException {
        return new ProdutoCopia(r.getLong(1), r.getLong(2), r.getString(3), r.getInt(4), r.getInt(5), r.getInt(6), r.getBoolean(7));
    }
}
