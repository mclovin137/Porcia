package porcia.pedidos.pedido.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import org.jboss.logging.Logger;
import porcia.pedidos.pagamento.dominio.PagamentoSemResposta;
import porcia.pedidos.pagamento.integracao.IPagamento;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.PedidoEmAberto;

/** Resolve o que ficou para trás: processo que caiu no meio, pagamento sem resposta ou reserva vencida. */
@ApplicationScoped
public class ConciliarPedidosActor {

    private static final Logger REGISTRO = Logger.getLogger(ConciliarPedidosActor.class);
    private static final int LOTE = 50;

    private final IPedidoDAO pedidos;
    private final IPagamento pagamento;
    private final ConcluirPedidoActor concluir;

    public ConciliarPedidosActor(IPedidoDAO pedidos, IPagamento pagamento, ConcluirPedidoActor concluir) {
        this.pedidos = pedidos;
        this.pagamento = pagamento;
        this.concluir = concluir;
    }

    /** Devolve quantos pedidos tentou resolver. */
    public int executar() {
        List<PedidoEmAberto> lote = pedidos.assumirEmAberto(LOTE);
        for (PedidoEmAberto p : lote) {
            try {
                conciliar(p);
            } catch (PagamentoSemResposta e) {
                REGISTRO.warnf("pedido %s continua sem resposta do pagamento", p.id());
            }
        }
        return lote.size();
    }

    /**
     * Reserva vencida só é devolvida depois que o pagamento garante que não vai cobrar. Se ele estiver fora do ar, o estoque espera: prender uma unidade
     * por mais tempo é melhor do que cobrar por algo que já foi vendido a outra pessoa.
     */
    private void conciliar(PedidoEmAberto p) {
        concluir.executar(p.id(), p.vencido() ? pagamento.cancelar(p.id()) : pagamento.cobrar(p.id(), p.totalCentavos(), p.cenario()));
    }
}
