package porcia.pedidos.pagamento.integracao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pagamento.cobranca.dominio.Situacao;
import porcia.pedidos.pagamento.dominio.PagamentoSemResposta;

public class PagamentoHttp implements IPagamento {

    private static final Duration PRAZO = Duration.ofSeconds(2);

    private final HttpClient cliente = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofMillis(500)).build();
    private final URI url;
    private final ObjectMapper json;

    public PagamentoHttp(URI url, ObjectMapper json) {
        this.url = url;
        this.json = json;
    }

    @Override
    public Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("valorCentavos", valorCentavos);
        corpo.put("cenario", cenario);
        return enviar("/api/v1/cobrancas/" + pedido, corpo);
    }

    @Override
    public Situacao cancelar(UUID pedido) {
        return enviar("/api/v1/cobrancas/" + pedido + "/cancelamento", Map.of());
    }

    /** Qualquer coisa diferente de uma resposta clara vira {@link PagamentoSemResposta}. */
    private Situacao enviar(String caminho, Map<String, Object> corpo) {
        try {
            HttpRequest pedido = HttpRequest.newBuilder(url.resolve(caminho)).timeout(PRAZO).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(corpo))).build();
            HttpResponse<String> resposta = cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 200) {
                throw new PagamentoSemResposta("pagamento respondeu " + resposta.statusCode(), null);
            }
            return Situacao.valueOf(json.readTree(resposta.body()).path("situacao").asText());
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new PagamentoSemResposta("resposta ilegível do pagamento", e);
        } catch (IOException e) {
            throw new PagamentoSemResposta("pagamento fora do ar", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PagamentoSemResposta("prazo do pagamento vencido", e);
        }
    }
}
