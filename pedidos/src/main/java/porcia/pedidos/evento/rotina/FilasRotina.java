package porcia.pedidos.evento.rotina;

import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.ArrayList;
import java.util.List;
import porcia.pedidos.evento.integracao.IConsumidor;

/** Liga um consumidor por fila quando os eventos passam pelo SQS. */
@ApplicationScoped
class FilasRotina {

    private final List<IConsumidor> consumidores;
    private final List<Thread> linhas = new ArrayList<>();

    FilasRotina(List<IConsumidor> consumidores) {
        this.consumidores = consumidores;
    }

    void ligar(@Observes StartupEvent partida) {
        for (IConsumidor c : consumidores) {
            linhas.add(Thread.ofPlatform().name("fila-" + c.fila()).daemon().start(c));
        }
    }

    /** Termina a mensagem em andamento. O que ficar no meio volta para a fila e é tratado de novo por outra réplica. */
    void desligar(@Observes ShutdownEvent fim) throws InterruptedException {
        consumidores.forEach(IConsumidor::parar);
        for (Thread linha : linhas) {
            linha.join(7000);
        }
    }
}
