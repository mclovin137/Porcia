package porcia.pagamento.cobranca.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.pagamento.cobranca.dao.ICobrancaDAO;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pagamento.cobranca.dominio.Cobranca;
import porcia.pagamento.cobranca.dominio.Situacao;
import porcia.pagamento.cobranca.service.CobrancaService;

/** Usado pelo serviço de pagamento e, na loja pública, dentro de pedidos. Cobrar de novo devolve a mesma resposta. */
@ApplicationScoped
public class CobrarActor {

    private final ICobrancaDAO cobrancas;
    private final CobrancaService service;
    private final Duration atraso;

    CobrarActor(ICobrancaDAO cobrancas, CobrancaService service, @ConfigProperty(name = "porcia.pagamento.atraso", defaultValue = "3S") Duration atraso) {
        this.cobrancas = cobrancas;
        this.service = service;
        this.atraso = atraso;
    }

    public Situacao executar(UUID pedido, long valorCentavos, Cenario cenario) {
        boolean nova = cobrancas.gravarSeNova(pedido, new Cobranca(service.decidir(cenario), valorCentavos));
        if (nova && cenario == Cenario.DEMORAR) {
            demorar();
        }
        Cobranca gravada = cobrancas.ler(pedido);
        service.conferirValor(gravada, valorCentavos);
        return gravada.situacao();
    }

    private void demorar() {
        try {
            Thread.sleep(atraso);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("resposta interrompida", e);
        }
    }
}
