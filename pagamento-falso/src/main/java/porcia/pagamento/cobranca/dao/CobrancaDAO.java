package porcia.pagamento.cobranca.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.comum.Banco;
import porcia.pagamento.cobranca.dominio.Cobranca;
import porcia.pagamento.cobranca.dominio.Situacao;

@ApplicationScoped
public class CobrancaDAO implements ICobrancaDAO {

    private final Banco banco;

    CobrancaDAO(Banco banco) {
        this.banco = banco;
    }

    @Override
    public boolean gravarSeNova(UUID pedido, Cobranca cobranca) {
        return banco.executar("insert into cobranca (pedido_id, valor_centavos, situacao) values (?, ?, ?) on conflict (pedido_id) do nothing",
                pedido, cobranca.valorCentavos(), cobranca.situacao().name()) == 1;
    }

    @Override
    public Cobranca ler(UUID pedido) {
        return banco.buscar("select situacao, valor_centavos from cobranca where pedido_id = ?",
                r -> new Cobranca(Situacao.valueOf(r.getString(1)), r.getLong(2)), pedido).orElseThrow();
    }
}
