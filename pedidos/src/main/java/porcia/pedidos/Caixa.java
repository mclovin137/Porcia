package porcia.pedidos;

import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.exceptions.FaultToleranceException;
import org.jboss.logging.Logger;
import porcia.comum.evento.builder.EventoBuilder;
import porcia.comum.evento.dao.OutboxDAO;
import porcia.comum.evento.dto.PedidoConfirmado;
import porcia.pagamento.cobranca.dominio.Situacao;
import porcia.pedidos.estoque.dao.EstoqueDAO;
import porcia.pedidos.pagamento.dominio.PagamentoSemResposta;
import porcia.pedidos.pagamento.integracao.CobradorComPrazo;
import porcia.pedidos.pagamento.integracao.IPagamento;

/** Leva o pedido reservado até um estado final. Nenhuma chamada ao pagamento acontece com transação aberta. */
@ApplicationScoped
public class Caixa {

    private static final Logger REGISTRO = Logger.getLogger(Caixa.class);
    private static final int LOTE = 50;

    private final Pedidos pedidos;
    private final EstoqueDAO estoque;
    private final EventoBuilder eventos;
    private final OutboxDAO outbox;
    private final CobradorComPrazo cobrador;
    private final IPagamento pagamento;
    private final MeterRegistry metricas;

    Caixa(Pedidos pedidos, EstoqueDAO estoque, EventoBuilder eventos, OutboxDAO outbox, CobradorComPrazo cobrador, IPagamento pagamento,
          MeterRegistry metricas) {
        this.pedidos = pedidos;
        this.estoque = estoque;
        this.eventos = eventos;
        this.outbox = outbox;
        this.cobrador = cobrador;
        this.pagamento = pagamento;
        this.metricas = metricas;
    }

    /** Chamado enquanto a pessoa espera. Sem resposta clara, o pedido fica em análise e a rotina termina o trabalho. */
    public void cobrar(Pedidos.EmAberto p) {
        try {
            concluir(p.id(), cobrador.cobrar(p.id(), p.totalCentavos(), p.cenario()));
        } catch (PagamentoSemResposta | FaultToleranceException e) {
            REGISTRO.infof("pedido %s em análise: %s", p.id(), e.getMessage());
            pedidos.analisar(p.id());
        }
    }

    /** Resolve o que ficou para trás: processo que caiu no meio, pagamento sem resposta ou reserva vencida. */
    public int conciliar() {
        List<Pedidos.EmAberto> lote = pedidos.assumirEmAberto(LOTE);
        for (Pedidos.EmAberto p : lote) {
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
    private void conciliar(Pedidos.EmAberto p) {
        concluir(p.id(), p.vencido() ? pagamento.cancelar(p.id()) : pagamento.cobrar(p.id(), p.totalCentavos(), p.cenario()));
    }

    private void concluir(UUID id, Situacao situacao) {
        Estado para = switch (situacao) {
            case APROVADA -> Estado.CONFIRMADO;
            case RECUSADA -> Estado.RECUSADO;
            case CANCELADA -> Estado.EXPIRADO;
        };
        if (QuarkusTransaction.requiringNew().call(() -> mudar(id, para))) {
            metricas.counter("porcia_pedidos", "estado", para.name()).increment();
        }
    }

    /** Estado, estoque e evento mudam juntos ou não mudam. */
    private boolean mudar(UUID id, Estado para) {
        if (!pedidos.mudar(id, para, Estado.RESERVADO, Estado.EM_ANALISE)) {
            return false;
        }
        if (para == Estado.CONFIRMADO) {
            estoque.vender(id);
            outbox.gravar(eventos.montar(new PedidoConfirmado(id)));
        } else {
            estoque.devolver(id);
        }
        return true;
    }
}
