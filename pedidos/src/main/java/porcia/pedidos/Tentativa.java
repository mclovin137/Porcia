package porcia.pedidos;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Retry;
import porcia.pagamento.Cenario;
import porcia.pagamento.Situacao;

/** Uma nova tentativa para falha rápida, e um disjuntor que poupa 5 segundos ao pagamento quando metade das últimas 20 chamadas falhou. */
@ApplicationScoped
class Tentativa {

    private final Pagamento pagamento;

    Tentativa(Pagamento pagamento) {
        this.pagamento = pagamento;
    }

    @Retry(maxRetries = 1, delay = 50, jitter = 25, retryOn = Pagamento.SemResposta.class)
    @CircuitBreaker(requestVolumeThreshold = 20, failureRatio = 0.5, delay = 5000, failOn = Pagamento.SemResposta.class)
    Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario) {
        return pagamento.cobrar(pedido, valorCentavos, cenario);
    }
}
