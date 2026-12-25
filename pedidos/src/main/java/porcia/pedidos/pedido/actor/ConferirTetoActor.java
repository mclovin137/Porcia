package porcia.pedidos.pedido.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.pedidos.pedido.dao.PedidoDAO;
import porcia.pedidos.pedido.dominio.NovoPedido;
import porcia.pedidos.pedido.service.PedidoService;

/** Sessão nova é de graça, então o teto conta por visitante. Roda dentro da transação da reserva. */
@ApplicationScoped
public class ConferirTetoActor {

    private final PedidoDAO pedidos;
    private final PedidoService service;
    private final int teto;
    private final Duration periodo;

    ConferirTetoActor(PedidoDAO pedidos, PedidoService service, @ConfigProperty(name = "porcia.visitante.teto") int teto,
                      @ConfigProperty(name = "porcia.visitante.periodo") Duration periodo) {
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
        pedidos.travarVisitante(novo.visitante());
        service.conferirTeto(novo.itens(), pedidos.unidadesDoVisitante(novo.visitante(), periodo), teto);
    }
}
