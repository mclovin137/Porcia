package porcia.pedidos;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Exige o mesmo ritual de acesso do Ariel verdadeiro. O teste o controla por HTTP: {@code /_estado?fora=true} e {@code /_cotacoes}. */
public class ArielFalso implements QuarkusTestResourceLifecycleManager {

    /** Diferente do padrão, para provar que o caminho sai da configuração. */
    private static final String API = "/outra/api/v9";
    private static final String LOGIN = "username=loja%40porcia.test&password=senha+%26+cia";

    private HttpServer servidor;
    private boolean sessaoValida;
    private boolean foraDoAr;
    private int cotacoes;

    @Override
    public Map<String, String> start() {
        try {
            servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        servidor.createContext(API + "/csrf", t -> {
            t.getResponseHeaders().add("Set-Cookie", "XSRF-TOKEN=" + (sessaoValida ? "depois" : "antes") + "; Path=/");
            responder(t, 204, "");
        });
        servidor.createContext(API + "/login", t -> {
            sessaoValida = LOGIN.equals(corpo(t)) && "antes".equals(token(t));
            responder(t, sessaoValida ? 204 : 401, "");
        });
        servidor.createContext(API + "/cotacoes", this::cotar);
        servidor.createContext("/_cotacoes", t -> responder(t, 200, Integer.toString(cotacoes)));
        servidor.createContext("/_estado", t -> {
            foraDoAr = "fora=true".equals(t.getRequestURI().getQuery());
            sessaoValida = false;
            responder(t, 204, "");
        });
        servidor.start();
        String url = "http://localhost:" + servidor.getAddress().getPort();
        return Map.of("porcia.frete.onde", "ariel", "porcia.frete.ariel.url", url, "porcia.frete.ariel.caminho", API,
                "porcia.frete.ariel.usuario", "loja@porcia.test", "porcia.frete.ariel.senha", "senha & cia",
                "porcia.fila.ativa", "true", "porcia.fila.por-segundo", "2");
    }

    private void cotar(HttpExchange t) throws IOException {
        String corpo = corpo(t);
        if (foraDoAr) {
            responder(t, 503, "");
        } else if (!sessaoValida || !"depois".equals(token(t))) {
            responder(t, 403, "");
        } else {
            cotacoes++;
            int total = corpo.contains("\"pesoKg\":1") ? 1800 : 9900;
            responder(t, 201, "{\"opcoes\":[{\"transportadora\":\"Rota Sul\",\"totalCentavos\":" + total + ",\"prazoDiasUteis\":4}]}");
        }
    }

    private static String token(HttpExchange t) {
        return t.getRequestHeaders().getFirst("X-XSRF-TOKEN");
    }

    private static String corpo(HttpExchange t) throws IOException {
        return new String(t.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void responder(HttpExchange t, int status, String corpo) throws IOException {
        byte[] b = corpo.getBytes(StandardCharsets.UTF_8);
        t.sendResponseHeaders(status, b.length == 0 ? -1 : b.length);
        t.getResponseBody().write(b);
        t.close();
    }

    @Override
    public void stop() {
        servidor.stop(0);
    }
}
