package porcia.pedidos.medida.actor;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.concurrent.atomic.AtomicLong;
import porcia.pedidos.medida.dao.MedidaDAO;

/** O que está parado: pedidos sem estado final e eventos por enviar. Subir sem parar é sinal de pagamento ou fila fora do ar. */
@ApplicationScoped
public class MedirPendenciasActor {

    private final MedidaDAO medidas;
    private final AtomicLong emAberto;
    private final AtomicLong eventos;

    MedirPendenciasActor(MedidaDAO medidas, MeterRegistry metricas) {
        this.medidas = medidas;
        this.emAberto = metricas.gauge("porcia_pedidos_em_aberto", new AtomicLong());
        this.eventos = metricas.gauge("porcia_eventos_pendentes", new AtomicLong());
    }

    public void executar() {
        emAberto.set(medidas.pedidosEmAberto());
        eventos.set(medidas.eventosPendentes());
    }
}
