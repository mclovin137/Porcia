package porcia.comum;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import org.eclipse.microprofile.config.ConfigProvider;

/** Compara o OpenAPI que o serviço gera com o que está em {@code docs/api}. Para atualizar: {@code mvn verify -Dporcia.openapi.gravar=true}. */
public final class ContratoVersionado {

    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private ContratoVersionado() {
    }

    public static void conferir(String servico) throws IOException, InterruptedException {
        int porta = ConfigProvider.getConfig().getValue("quarkus.management.test-port", Integer.class);
        HttpRequest pedido = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/q/openapi?format=json")).build();
        HttpResponse<String> resposta = HttpClient.newHttpClient().send(pedido, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, resposta.statusCode());
        Path arquivo = pasta().resolve(servico + ".json");
        if (Boolean.getBoolean("porcia.openapi.gravar")) {
            Files.writeString(arquivo, JSON.writeValueAsString(JSON.readTree(resposta.body())) + "\n");
        }
        assertEquals(JSON.readTree(arquivo.toFile()), JSON.readTree(resposta.body()),
                "o contrato mudou: rode mvn verify -Dporcia.openapi.gravar=true e faça commit de docs/api/" + servico + ".json");
    }

    private static Path pasta() {
        Path raiz = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(raiz.resolve("docs/api"))) {
            raiz = raiz.getParent();
        }
        return raiz.resolve("docs/api");
    }
}
