package porcia.pedidos.pagamento.integracao;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Retry;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pagamento.cobranca.dominio.Situacao;
import porcia.pedidos.pagamento.dominio.PagamentoSemResposta;

/** Uma nova tentativa para falha rápida, e um disjuntor que poupa 5 segundos ao pagamento quando metade das últimas 20 chamadas falhou. */
@ApplicationScoped
public class TentativaDeCobranca {

    private final IPagamento pagamento;

    public TentativaDeCobranca(IPagamento pagamento) {
        this.pagamento = pagamento;
    }

    @Retry(maxRetries = 1, delay = 50, jitter = 25, retryOn = PagamentoSemResposta.class)
    @CircuitBreaker(requestVolumeThreshold = 20, failureRatio = 0.5, delay = 5000, failOn = PagamentoSemResposta.class)
    Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario) {
        return pagamento.cobrar(pedido, valorCentavos, cenario);
    }
}
