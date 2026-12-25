package porcia.catalogo;

import java.sql.ResultSet;
import java.sql.SQLException;
import porcia.comum.evento.dto.ProdutoAlterado;

record Produto(long id, String nome, String descricao, int precoCentavos, int pesoGramas, int volumeCm3, String foto, boolean ativo, long versao) {

    static final String COLUNAS = "id, nome, descricao, preco_centavos, peso_gramas, volume_cm3, foto, ativo, versao";

    static Produto ler(ResultSet r) throws SQLException {
        return new Produto(r.getLong(1), r.getString(2), r.getString(3), r.getInt(4), r.getInt(5), r.getInt(6), r.getString(7), r.getBoolean(8),
                r.getLong(9));
    }

    ProdutoAlterado evento() {
        return new ProdutoAlterado(id, versao, nome, precoCentavos, pesoGramas, volumeCm3, ativo);
    }
}
