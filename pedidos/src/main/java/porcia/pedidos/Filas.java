package porcia.pedidos;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import software.amazon.awssdk.services.sqs.SqsClient;

/** Liga um consumidor por fila quando os eventos passam pelo SQS. */
@ApplicationScoped
class Filas {

    private final SqsClient sqs;
    private final ObjectMapper json;
    private final Tratador tratador;
    private final boolean ligadas;
    private final List<String> nomes;
    private final List<Consumidor> consumidores = new ArrayList<>();
    private final List<Thread> linhas = new ArrayList<>();

    Filas(SqsClient sqs, ObjectMapper json, Tratador tratador, @ConfigProperty(name = "porcia.eventos.destino") String destino,
          @ConfigProperty(name = "porcia.eventos.fila-produtos") String filaProdutos,
          @ConfigProperty(name = "porcia.eventos.fila-pedidos") String filaPedidos) {
        this.sqs = sqs;
        this.json = json;
        this.tratador = tratador;
        this.ligadas = "sqs".equals(destino);
        this.nomes = List.of(filaProdutos, filaPedidos);
    }

    void ligar(@Observes StartupEvent partida) {
        if (!ligadas) {
            return;
        }
        for (String nome : nomes) {
            Consumidor c = new Consumidor(sqs, json, nome, tratador::tratar);
            consumidores.add(c);
            linhas.add(Thread.ofPlatform().name("fila-" + nome).daemon().start(c));
        }
    }

    /** Termina a mensagem em andamento. O que ficar no meio volta para a fila e é tratado de novo por outra réplica. */
    void desligar(@Observes ShutdownEvent fim) throws InterruptedException {
        consumidores.forEach(Consumidor::parar);
        for (Thread linha : linhas) {
            linha.join(7000);
        }
    }
}
