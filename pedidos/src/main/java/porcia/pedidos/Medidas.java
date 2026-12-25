package porcia.pedidos;

import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.concurrent.atomic.AtomicLong;
import porcia.comum.Banco;

/** O que está parado: pedidos sem estado final e eventos por enviar. Subir sem parar é sinal de pagamento ou fila fora do ar. */
@ApplicationScoped
class Medidas {

    private final Banco banco;
    private final AtomicLong emAberto;
    private final AtomicLong eventos;

    Medidas(Banco banco, MeterRegistry metricas) {
        this.banco = banco;
        this.emAberto = metricas.gauge("porcia_pedidos_em_aberto", new AtomicLong());
        this.eventos = metricas.gauge("porcia_eventos_pendentes", new AtomicLong());
    }

    @Scheduled(every = "{porcia.medidas.intervalo}")
    void medir() {
        emAberto.set(contar("pedido where estado in ('RESERVADO', 'EM_ANALISE')"));
        eventos.set(contar("outbox where enviado_em is null"));
    }

    private long contar(String oque) {
        return banco.buscar("select count(*) from " + oque, r -> r.getLong(1)).orElseThrow();
    }
}
