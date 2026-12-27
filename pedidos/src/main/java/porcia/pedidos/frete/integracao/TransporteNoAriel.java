package porcia.pedidos.frete.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import porcia.pedidos.configuracao.IConfiguracaoDoFrete;
import porcia.pedidos.frete.dominio.Carga;
import porcia.pedidos.frete.dominio.Frete;

/** Cota no Ariel com um usuário de cliente. A sessão dele é reaproveitada, e refeita quando vence. */
public class TransporteNoAriel implements ITransporte {

    private static final String JSON = "application/json";

    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient cliente;
    private final ObjectMapper json;
    private final URI url;
    private final String caminho;
    private final String origem;
    private final String usuario;
    private final String senha;
    private final Duration prazo;

    public TransporteNoAriel(IConfiguracaoDoFrete c, ObjectMapper json) {
        this.cliente = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).cookieHandler(cookies).connectTimeout(c.ariel().prazo()).build();
        this.json = json;
        this.url = c.ariel().url();
        this.caminho = c.ariel().caminho();
        this.origem = c.origem();
        this.usuario = c.ariel().usuario().orElseThrow(() -> new IllegalArgumentException("falta porcia.frete.ariel.usuario"));
        this.senha = c.ariel().senha().orElseThrow(() -> new IllegalArgumentException("falta porcia.frete.ariel.senha"));
        this.prazo = c.ariel().prazo();
    }

    /** A primeira opção é a que o Ariel recomenda. */
    @Override
    public Frete cotar(String uf, Carga carga) {
        try {
            String corpo = json.writeValueAsString(Map.of("ufOrigem", origem, "ufDestino", uf, "pesoKg", carga.pesoKg(), "cubagemDm3", carga.cubagemDm3(),
                    "valorNotaCentavos", carga.valorCentavos()));
            HttpResponse<String> r = enviar("/cotacoes", JSON, corpo);
            if (r.statusCode() == 401 || r.statusCode() == 403) {
                entrar();
                r = enviar("/cotacoes", JSON, corpo);
            }
            JsonNode melhor = r.statusCode() == 201 ? json.readTree(r.body()).path("opcoes").path(0) : null;
            if (melhor == null || !melhor.path("totalCentavos").canConvertToLong()) {
                throw new IllegalStateException("o Ariel não trouxe opção de frete (resposta " + r.statusCode() + ")");
            }
            return new Frete(melhor.path("totalCentavos").asLong(), melhor.path("prazoDiasUteis").asInt(), melhor.path("transportadora").asText());
        } catch (IOException e) {
            throw new IllegalStateException("Ariel fora do ar", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("cotação interrompida", e);
        }
    }

    private void entrar() throws IOException, InterruptedException {
        lerToken();
        HttpResponse<String> r = enviar("/login", "application/x-www-form-urlencoded", "username=" + codificar(usuario) + "&password=" + codificar(senha));
        if (r.statusCode() != 204) {
            throw new IllegalStateException("o Ariel recusou o acesso (resposta " + r.statusCode() + ")");
        }
        lerToken();
    }

    /** O Ariel troca o token contra falsificação a cada acesso; esta leitura traz o atual no cookie. */
    private void lerToken() throws IOException, InterruptedException {
        cliente.send(HttpRequest.newBuilder(destino("/csrf")).timeout(prazo).build(), HttpResponse.BodyHandlers.discarding());
    }

    private HttpResponse<String> enviar(String rota, String tipo, String corpo) throws IOException, InterruptedException {
        String token = cookies.getCookieStore().getCookies().stream().filter(c -> "XSRF-TOKEN".equals(c.getName())).map(HttpCookie::getValue)
                .findFirst().orElse("");
        HttpRequest pedido = HttpRequest.newBuilder(destino(rota)).timeout(prazo).header("Content-Type", tipo).header("X-XSRF-TOKEN", token)
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build();
        return cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
    }

    private URI destino(String rota) {
        return url.resolve(caminho + rota);
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
