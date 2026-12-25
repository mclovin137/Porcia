package porcia.pedidos.medida.rotina;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.pedidos.medida.actor.MedirPendenciasActor;

@ApplicationScoped
class MedidaRotina {

    private final MedirPendenciasActor medir;

    MedidaRotina(MedirPendenciasActor medir) {
        this.medir = medir;
    }

    @Scheduled(every = "{porcia.medidas.intervalo}")
    void medir() {
        medir.executar();
    }
}
