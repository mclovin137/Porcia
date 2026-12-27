package porcia.catalogo.evento.integracao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import porcia.comum.evento.dto.EventoDTO;
import porcia.comum.evento.integracao.IPublicador;

/** Na loja pública não há fila: o catálogo entrega os eventos direto a pedidos. A outbox repete se ele estiver dormindo. */
public class PublicadorHttp implements IPublicador {

    private static final Duration PRAZO = Duration.ofSeconds(90);

    private final HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final URI url;
    private final String token;
    private final ObjectMapper json;

    public PublicadorHttp(URI url, String token, ObjectMapper json) {
        this.url = url;
        this.token = token;
        this.json = json;
    }

    @Override
    public void publicar(List<EventoDTO> eventos) {
        try {
            HttpRequest pedido = HttpRequest.newBuilder(url).timeout(PRAZO).header("Authorization", "Bearer " + token)
                    .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(eventos))).build();
            int status = cliente.send(pedido, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status != 204) {
                throw new IllegalStateException("pedidos respondeu " + status);
            }
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("evento não serializável", e);
        } catch (IOException e) {
            throw new IllegalStateException("pedidos fora do ar", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("entrega interrompida", e);
        }
    }
}
