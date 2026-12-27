package porcia.comum;

import jakarta.enterprise.context.ApplicationScoped;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;

/** SQL direto sobre o pool. Dentro de uma transação, as chamadas usam a mesma conexão. */
@ApplicationScoped
public class Banco {

    @FunctionalInterface
    public interface ILeitor<T> {
        T ler(ResultSet linha) throws SQLException;
    }

    private final DataSource fonte;

    Banco(DataSource fonte) {
        this.fonte = fonte;
    }

    public <T> List<T> listar(String sql, ILeitor<T> leitor, Object... parametros) {
        try (Connection c = fonte.getConnection(); PreparedStatement p = preparar(c, sql, parametros); ResultSet r = p.executeQuery()) {
            List<T> linhas = new ArrayList<>();
            while (r.next()) {
                linhas.add(leitor.ler(r));
            }
            return linhas;
        } catch (SQLException e) {
            throw new FalhaNoBanco(e);
        }
    }

    public <T> Optional<T> buscar(String sql, ILeitor<T> leitor, Object... parametros) {
        return listar(sql, leitor, parametros).stream().findFirst();
    }

    /** Executa um comando e devolve quantas linhas mudaram. */
    public int executar(String sql, Object... parametros) {
        try (Connection c = fonte.getConnection(); PreparedStatement p = preparar(c, sql, parametros)) {
            return p.executeUpdate();
        } catch (SQLException e) {
            throw new FalhaNoBanco(e);
        }
    }

    private static PreparedStatement preparar(Connection c, String sql, Object... parametros) throws SQLException {
        PreparedStatement p = c.prepareStatement(sql);
        for (int i = 0; i < parametros.length; i++) {
            p.setObject(i + 1, parametros[i] instanceof UUID[] ids ? c.createArrayOf("uuid", ids) : parametros[i]);
        }
        return p;
    }

    public static class FalhaNoBanco extends RuntimeException {
        private static final long serialVersionUID = 1L;

        FalhaNoBanco(SQLException causa) {
            super("falha no banco, SQLState " + causa.getSQLState(), causa);
        }
    }
}
