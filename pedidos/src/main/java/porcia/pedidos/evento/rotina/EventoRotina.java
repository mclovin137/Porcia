package porcia.pedidos.evento.rotina;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.evento.actor.PublicarPendentesActor;
import porcia.comum.evento.integracao.IPublicador;

@ApplicationScoped
class EventoRotina {

    private final PublicarPendentesActor publicarPendentes;
    private final IPublicador destino;

    EventoRotina(PublicarPendentesActor publicarPendentes, IPublicador destino) {
        this.publicarPendentes = publicarPendentes;
        this.destino = destino;
    }

    @Scheduled(every = "{porcia.eventos.intervalo}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void publicar() {
        publicarPendentes.executar(destino);
    }
}
