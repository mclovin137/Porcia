package porcia.pedidos.pedido.rotina;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.pedidos.Caixa;

/** Pode rodar em várias réplicas ao mesmo tempo: cada pedido tem um dono só por vez. */
@ApplicationScoped
class ConciliacaoRotina {

    private final Caixa caixa;

    ConciliacaoRotina(Caixa caixa) {
        this.caixa = caixa;
    }

    @Scheduled(every = "{porcia.reserva.intervalo}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void conciliar() {
        caixa.conciliar();
    }
}
