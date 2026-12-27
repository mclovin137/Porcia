package porcia.comum.evento.actor;

import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import porcia.comum.evento.dao.IOutboxDAO;
import porcia.comum.evento.dto.EventoDTO;
import porcia.comum.evento.integracao.IPublicador;

/**
 * Entrega os eventos da outbox "pelo menos uma vez": se o processo cai depois de enviar e antes de marcar, o evento sai de novo com o mesmo id.
 * Réplicas em paralelo pegam linhas diferentes.
 */
@ApplicationScoped
public class PublicarPendentesActor {

    public static final int LOTE = 10;

    private final IOutboxDAO outbox;
    private final MeterRegistry metricas;

    PublicarPendentesActor(IOutboxDAO outbox, MeterRegistry metricas) {
        this.outbox = outbox;
        this.metricas = metricas;
    }

    public int executar(IPublicador destino) {
        int total = 0;
        int enviados;
        do {
            enviados = QuarkusTransaction.requiringNew().call(() -> publicarLote(destino));
            total += enviados;
        } while (enviados == LOTE);
        if (total > 0) {
            metricas.counter("porcia_eventos_publicados").increment(total);
        }
        return total;
    }

    private int publicarLote(IPublicador destino) {
        List<EventoDTO> lote = outbox.travarPendentes(LOTE);
        if (!lote.isEmpty()) {
            destino.publicar(lote);
            outbox.marcarEnviados(lote);
        }
        return lote.size();
    }
}
