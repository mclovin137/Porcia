package porcia.catalogo.produto.rotina;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import porcia.catalogo.produto.actor.ConferirPrazosActor;

/** Impede o serviço de subir com um cache que entregaria fotos vencidas. */
@ApplicationScoped
class PartidaRotina {

    private final ConferirPrazosActor conferir;

    PartidaRotina(ConferirPrazosActor conferir) {
        this.conferir = conferir;
    }

    void aoSubir(@Observes StartupEvent partida) {
        conferir.executar();
    }
}
