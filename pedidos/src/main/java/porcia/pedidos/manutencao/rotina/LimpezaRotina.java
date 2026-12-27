package porcia.pedidos.manutencao.rotina;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.registro.actor.LimparRegistrosActor;
import porcia.pedidos.manutencao.actor.LimparVencidosActor;

@ApplicationScoped
class LimpezaRotina {

    private final LimparVencidosActor limpar;
    private final LimparRegistrosActor limparRegistros;

    LimpezaRotina(LimparVencidosActor limpar, LimparRegistrosActor limparRegistros) {
        this.limpar = limpar;
        this.limparRegistros = limparRegistros;
    }

    @Scheduled(every = "6h", delayed = "5m")
    void limpar() {
        limpar.executar();
        limparRegistros.executar();
    }
}
