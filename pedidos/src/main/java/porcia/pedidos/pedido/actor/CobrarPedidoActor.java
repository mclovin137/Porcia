package porcia.pedidos.pedido.actor;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.faulttolerance.exceptions.FaultToleranceException;
import org.jboss.logging.Logger;
import porcia.pedidos.pagamento.dominio.PagamentoSemResposta;
import porcia.pedidos.pagamento.integracao.CobradorComPrazo;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.PedidoEmAberto;

/** Chamado enquanto a pessoa espera. Sem resposta clara, o pedido fica em análise e a conciliação termina o trabalho. */
@ApplicationScoped
public class CobrarPedidoActor {

    private static final Logger REGISTRO = Logger.getLogger(CobrarPedidoActor.class);

    private final CobradorComPrazo cobrador;
    private final ConcluirPedidoActor concluir;
    private final IPedidoDAO pedidos;

    CobrarPedidoActor(CobradorComPrazo cobrador, ConcluirPedidoActor concluir, IPedidoDAO pedidos) {
        this.cobrador = cobrador;
        this.concluir = concluir;
        this.pedidos = pedidos;
    }

    public void executar(PedidoEmAberto p) {
        try {
            concluir.executar(p.id(), cobrador.cobrar(p.id(), p.totalCentavos(), p.cenario()));
        } catch (PagamentoSemResposta | FaultToleranceException e) {
            REGISTRO.infof("pedido %s em análise: %s", p.id(), e.getMessage());
            pedidos.analisar(p.id());
        }
    }
}
