package porcia.pagamento.cobranca.service;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pagamento.cobranca.dominio.Cobranca;
import porcia.pagamento.cobranca.dominio.Situacao;

@ApplicationScoped
public class CobrancaService {

    /** O pagamento é falso: quem decide é o cenário que a pessoa escolheu. */
    public Situacao decidir(Cenario cenario) {
        return cenario == Cenario.RECUSAR ? Situacao.RECUSADA : Situacao.APROVADA;
    }

    /** Uma cobrança cancelada responde a qualquer valor, porque nada será cobrado. */
    public void conferirValor(Cobranca gravada, long valorCentavos) {
        if (gravada.situacao() != Situacao.CANCELADA && gravada.valorCentavos() != valorCentavos) {
            throw new ErroNegocio(MotivoDaRecusa.CONFLITO, "VALOR_DIFERENTE", "Este pedido já foi cobrado com outro valor");
        }
    }
}
