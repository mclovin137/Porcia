package porcia.pedidos;

import java.sql.ResultSet;
import java.sql.SQLException;

public record ProdutoCopia(long id, String nome, int precoCentavos, int pesoGramas, int volumeCm3, boolean ativo) {

    static ProdutoCopia ler(ResultSet r) throws SQLException {
        return new ProdutoCopia(r.getLong(1), r.getString(2), r.getInt(3), r.getInt(4), r.getInt(5), r.getBoolean(6));
    }
}
