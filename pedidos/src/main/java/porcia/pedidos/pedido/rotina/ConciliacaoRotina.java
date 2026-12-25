package porcia.pedidos.pedido.rotina;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.pedidos.pedido.actor.ConciliarPedidosActor;

/** Pode rodar em várias réplicas ao mesmo tempo: cada pedido tem um dono só por vez. */
@ApplicationScoped
class ConciliacaoRotina {

    private final ConciliarPedidosActor conciliar;

    ConciliacaoRotina(ConciliarPedidosActor conciliar) {
        this.conciliar = conciliar;
    }

    @Scheduled(every = "{porcia.reserva.intervalo}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void conciliar() {
        conciliar.executar();
    }
}
