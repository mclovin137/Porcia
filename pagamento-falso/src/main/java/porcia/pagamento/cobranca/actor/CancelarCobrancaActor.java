package porcia.pagamento.cobranca.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.pagamento.cobranca.dao.ICobrancaDAO;
import porcia.pagamento.cobranca.dominio.Cobranca;
import porcia.pagamento.cobranca.dominio.Situacao;

/** Impede que uma cobrança atrasada passe. Se já foi aprovada ou recusada, nada muda e a resposta conta qual foi. */
@ApplicationScoped
public class CancelarCobrancaActor {

    private final ICobrancaDAO cobrancas;

    CancelarCobrancaActor(ICobrancaDAO cobrancas) {
        this.cobrancas = cobrancas;
    }

    public Situacao executar(UUID pedido) {
        cobrancas.gravarSeNova(pedido, new Cobranca(Situacao.CANCELADA, 0));
        return cobrancas.ler(pedido).situacao();
    }
}
