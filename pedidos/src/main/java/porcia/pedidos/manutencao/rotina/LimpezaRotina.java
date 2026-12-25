package porcia.pedidos.manutencao.rotina;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.pedidos.manutencao.actor.LimparVencidosActor;

@ApplicationScoped
class LimpezaRotina {

    private final LimparVencidosActor limpar;

    LimpezaRotina(LimparVencidosActor limpar) {
        this.limpar = limpar;
    }

    @Scheduled(every = "6h", delayed = "5m")
    void limpar() {
        limpar.executar();
    }
}
