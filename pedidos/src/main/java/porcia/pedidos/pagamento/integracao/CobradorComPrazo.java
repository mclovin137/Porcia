package porcia.pedidos.pagamento.integracao;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.Timeout;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pagamento.cobranca.dominio.Situacao;

/** O prazo de 800 ms cobre tudo o que a pessoa espera, inclusive a segunda tentativa. */
@ApplicationScoped
public class CobradorComPrazo implements ICobrador {

    private final TentativaDeCobranca tentativa;

    public CobradorComPrazo(TentativaDeCobranca tentativa) {
        this.tentativa = tentativa;
    }

    @Override
    @Timeout(800)
    public Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario) {
        return tentativa.cobrar(pedido, valorCentavos, cenario);
    }
}
