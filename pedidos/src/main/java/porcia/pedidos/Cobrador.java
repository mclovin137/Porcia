package porcia.pedidos;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.Timeout;
import porcia.pagamento.Cenario;
import porcia.pagamento.Situacao;

/** O prazo de 800 ms cobre tudo o que a pessoa espera, inclusive a segunda tentativa. */
@ApplicationScoped
class Cobrador {

    private final Tentativa tentativa;

    Cobrador(Tentativa tentativa) {
        this.tentativa = tentativa;
    }

    @Timeout(800)
    Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario) {
        return tentativa.cobrar(pedido, valorCentavos, cenario);
    }
}
