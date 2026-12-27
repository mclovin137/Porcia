package porcia.pedidos.evento.integracao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.function.Consumer;
import org.jboss.logging.Logger;
import porcia.comum.evento.dto.EventoDTO;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;

/** Lê uma fila até ser parado. A mensagem só é apagada depois de tratada; a que falha volta sozinha e, na quinta vez, vai para o descarte. */
public class ConsumidorSqs implements IConsumidor {

    private static final Logger REGISTRO = Logger.getLogger(ConsumidorSqs.class);
    private static final int ESPERA_SEGUNDOS = 5;

    private final SqsClient sqs;
    private final ObjectMapper json;
    private final String fila;
    private final Consumer<EventoDTO> tratador;
    private volatile boolean parado;

    public ConsumidorSqs(SqsClient sqs, ObjectMapper json, String fila, Consumer<EventoDTO> tratador) {
        this.sqs = sqs;
        this.json = json;
        this.fila = fila;
        this.tratador = tratador;
    }

    @Override
    public void run() {
        while (!parado) {
            try {
                String url = sqs.getQueueUrl(r -> r.queueName(fila)).queueUrl();
                while (!parado) {
                    rodada(url, ESPERA_SEGUNDOS);
                }
            } catch (SdkException e) {
                if (!parado) {
                    REGISTRO.warnf("fila %s indisponível: %s", fila, e.getMessage());
                    descansar();
                }
            }
        }
    }

    int rodada(String url, int espera) {
        List<Message> mensagens = sqs.receiveMessage(r -> r.queueUrl(url).maxNumberOfMessages(10).waitTimeSeconds(espera)).messages();
        for (Message m : mensagens) {
            if (tratou(m)) {
                sqs.deleteMessage(r -> r.queueUrl(url).receiptHandle(m.receiptHandle()));
            }
        }
        return mensagens.size();
    }

    private boolean tratou(Message m) {
        try {
            tratador.accept(json.readValue(m.body(), EventoDTO.class));
            return true;
        } catch (JsonProcessingException | RuntimeException e) {
            REGISTRO.errorf(e, "mensagem %s não tratada", m.messageId());
            return false;
        }
    }

    private static void descansar() {
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public String fila() {
        return fila;
    }

    @Override
    public void parar() {
        parado = true;
    }
}
