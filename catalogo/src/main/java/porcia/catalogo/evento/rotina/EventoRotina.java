package porcia.catalogo.evento.rotina;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.evento.actor.LimparEventosActor;
import porcia.comum.evento.actor.PublicarPendentesActor;
import porcia.comum.evento.integracao.IPublicador;

@ApplicationScoped
class EventoRotina {

    private final PublicarPendentesActor publicarPendentes;
    private final LimparEventosActor limparEventos;
    private final IPublicador destino;

    EventoRotina(PublicarPendentesActor publicarPendentes, LimparEventosActor limparEventos, IPublicador destino) {
        this.publicarPendentes = publicarPendentes;
        this.limparEventos = limparEventos;
        this.destino = destino;
    }

    @Scheduled(every = "{porcia.eventos.intervalo}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void publicar() {
        publicarPendentes.executar(destino);
    }

    @Scheduled(every = "6h", delayed = "5m")
    void limpar() {
        limparEventos.executar();
    }
}
