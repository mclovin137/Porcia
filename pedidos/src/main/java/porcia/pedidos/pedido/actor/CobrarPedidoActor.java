package porcia.pedidos.pedido.actor;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.exceptions.FaultToleranceException;
import org.jboss.logging.Logger;
import porcia.comum.registro.dao.IRegistroDAO;
import porcia.comum.registro.dominio.Autor;
import porcia.comum.registro.dominio.Registro;
import porcia.pedidos.pagamento.dominio.PagamentoSemResposta;
import porcia.pedidos.pagamento.integracao.ICobrador;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.EstadoDoPedido;
import porcia.pedidos.pedido.dominio.PedidoEmAberto;

/** Chamado enquanto a pessoa espera. Sem resposta clara, o pedido fica em análise e a conciliação termina o trabalho. */
@ApplicationScoped
public class CobrarPedidoActor {

    private static final Logger REGISTRO = Logger.getLogger(CobrarPedidoActor.class);

    private final ICobrador cobrador;
    private final ConcluirPedidoActor concluir;
    private final IPedidoDAO pedidos;
    private final IRegistroDAO registros;

    CobrarPedidoActor(ICobrador cobrador, ConcluirPedidoActor concluir, IPedidoDAO pedidos, IRegistroDAO registros) {
        this.cobrador = cobrador;
        this.concluir = concluir;
        this.pedidos = pedidos;
        this.registros = registros;
    }

    public void executar(PedidoEmAberto p) {
        try {
            concluir.executar(p.id(), cobrador.cobrar(p.id(), p.totalCentavos(), p.cenario()));
        } catch (PagamentoSemResposta | FaultToleranceException e) {
            REGISTRO.infof("pedido %s em análise: %s", p.id(), e.getMessage());
            QuarkusTransaction.requiringNew().run(() -> analisar(p.id()));
        }
    }

    private void analisar(UUID id) {
        if (pedidos.analisar(id)) {
            registros.incluir(new Registro(Autor.PAGAMENTO, "PEDIDO_MUDOU", "pedido " + id, EstadoDoPedido.EM_ANALISE.name(), id));
        }
    }
}
