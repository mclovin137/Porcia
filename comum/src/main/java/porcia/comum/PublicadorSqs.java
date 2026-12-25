package porcia.comum;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageBatchRequestEntry;

public class PublicadorSqs implements Publicador {

    private final SqsClient sqs;
    private final ObjectMapper json;
    private final String fila;
    private volatile String url;

    public PublicadorSqs(SqsClient sqs, ObjectMapper json, String fila) {
        this.sqs = sqs;
        this.json = json;
        this.fila = fila;
    }

    /** A fila recebe no máximo dez mensagens por chamada, que é também o tamanho do lote da outbox. */
    @Override
    public void publicar(List<Evento> eventos) {
        List<SendMessageBatchRequestEntry> entradas = new ArrayList<>();
        for (Evento e : eventos) {
            entradas.add(SendMessageBatchRequestEntry.builder().id(e.id().toString()).messageBody(texto(e)).build());
        }
        var resposta = sqs.sendMessageBatch(r -> r.queueUrl(url()).entries(entradas));
        if (!resposta.failed().isEmpty()) {
            throw new IllegalStateException(resposta.failed().size() + " eventos recusados pela fila");
        }
    }

    /** Só depois da primeira publicação: o serviço sobe mesmo com a fila fora do ar. */
    private String url() {
        if (url == null) {
            url = sqs.getQueueUrl(r -> r.queueName(fila)).queueUrl();
        }
        return url;
    }

    private String texto(Evento e) {
        try {
            return json.writeValueAsString(e);
        } catch (JsonProcessingException erro) {
            throw new IllegalStateException("evento não serializável: " + e.tipo(), erro);
        }
    }
}
