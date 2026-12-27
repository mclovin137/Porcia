package porcia.pedidos.pedido.actor;

import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.NovoPedido;
import porcia.pedidos.pedido.service.PedidoService;

/** Sessão nova é de graça, então o teto conta por visitante. Roda dentro da transação da reserva. */
@Startup
@ApplicationScoped
public class ConferirTetoActor {

    private final IPedidoDAO pedidos;
    private final PedidoService service;
    private final int teto;
    private final Duration periodo;

    ConferirTetoActor(IPedidoDAO pedidos, PedidoService service, @ConfigProperty(name = "porcia.visitante.teto") int teto,
                      @ConfigProperty(name = "porcia.visitante.periodo") Duration periodo,
                      @ConfigProperty(name = "porcia.borda.exigida", defaultValue = "false") boolean lojaPublica) {
        if (lojaPublica && (teto < 1 || !periodo.isPositive())) {
            throw new IllegalStateException("PORCIA_VISITANTE_TETO é obrigatório na loja pública");
        }
        this.pedidos = pedidos;
        this.service = service;
        this.teto = teto;
        this.periodo = periodo;
    }

    /** A trava vem antes da soma: duas compras simultâneas do mesmo visitante não leem o mesmo saldo. */
    public void executar(NovoPedido novo) {
        if (teto <= 0) {
            return;
        }
        pedidos.travarVizinhanca(novo.visitante());
        service.conferirTeto(novo.itens(), pedidos.unidadesLevadas(novo.visitante(), periodo), teto);
        pedidos.marcar(novo.id(), novo.visitante());
    }
}
