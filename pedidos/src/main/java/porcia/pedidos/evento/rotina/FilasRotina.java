package porcia.pedidos.evento.rotina;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.pedidos.evento.actor.TratarEventoActor;
import porcia.pedidos.evento.integracao.ConsumidorSqs;
import software.amazon.awssdk.services.sqs.SqsClient;

/** Liga um consumidor por fila quando os eventos passam pelo SQS. */
@ApplicationScoped
class FilasRotina {

    private final SqsClient sqs;
    private final ObjectMapper json;
    private final TratarEventoActor tratar;
    private final boolean ligadas;
    private final List<String> nomes;
    private final List<ConsumidorSqs> consumidores = new ArrayList<>();
    private final List<Thread> linhas = new ArrayList<>();

    FilasRotina(SqsClient sqs, ObjectMapper json, TratarEventoActor tratar, @ConfigProperty(name = "porcia.eventos.destino") String destino,
          @ConfigProperty(name = "porcia.eventos.fila-produtos") String filaProdutos,
          @ConfigProperty(name = "porcia.eventos.fila-pedidos") String filaPedidos) {
        this.sqs = sqs;
        this.json = json;
        this.tratar = tratar;
        this.ligadas = "sqs".equals(destino);
        this.nomes = List.of(filaProdutos, filaPedidos);
    }

    void ligar(@Observes StartupEvent partida) {
        if (!ligadas) {
            return;
        }
        for (String nome : nomes) {
            ConsumidorSqs c = new ConsumidorSqs(sqs, json, nome, tratar::executar);
            consumidores.add(c);
            linhas.add(Thread.ofPlatform().name("fila-" + nome).daemon().start(c));
        }
    }

    /** Termina a mensagem em andamento. O que ficar no meio volta para a fila e é tratado de novo por outra réplica. */
    void desligar(@Observes ShutdownEvent fim) throws InterruptedException {
        consumidores.forEach(ConsumidorSqs::parar);
        for (Thread linha : linhas) {
            linha.join(7000);
        }
    }
}
