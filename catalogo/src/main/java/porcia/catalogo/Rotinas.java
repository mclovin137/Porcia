package porcia.catalogo;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.Outbox;
import porcia.comum.Publicador;

@ApplicationScoped
class Rotinas {

    private final Outbox outbox;
    private final Publicador destino;

    Rotinas(Outbox outbox, Publicador destino) {
        this.outbox = outbox;
        this.destino = destino;
    }

    @Scheduled(every = "{porcia.eventos.intervalo}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void publicar() {
        outbox.publicarPendentes(destino);
    }

    @Scheduled(every = "6h", delayed = "5m")
    void limpar() {
        outbox.apagarAntigos();
    }
}
