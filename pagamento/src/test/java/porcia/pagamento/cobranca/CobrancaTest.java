package porcia.pagamento.cobranca;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThan;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

@QuarkusTest
class CobrancaTest {

    private static ValidatableResponse cobrar(UUID pedido, long valor, String cenario) {
        return given().contentType("application/json").body(Map.of("valorCentavos", valor, "cenario", cenario)).post("/api/v1/cobrancas/" + pedido).then();
    }

    private static ValidatableResponse cancelar(UUID pedido) {
        return given().post("/api/v1/cobrancas/" + pedido + "/cancelamento").then();
    }

    @Test
    void repetirNaoMudaAPrimeiraDecisao() {
        UUID pedido = UUID.randomUUID();
        cobrar(pedido, 100, "RECUSAR").statusCode(200).body("situacao", equalTo("RECUSADA"));
        cobrar(pedido, 100, "APROVAR").body("situacao", equalTo("RECUSADA"));
        cobrar(pedido, 200, "APROVAR").statusCode(409);
    }

    @Test
    void canceladoAntesNuncaEhCobrado() {
        UUID pedido = UUID.randomUUID();
        cancelar(pedido).statusCode(200).body("situacao", equalTo("CANCELADA"));
        cobrar(pedido, 100, "APROVAR").body("situacao", equalTo("CANCELADA"));
    }

    @Test
    void demoradoFicaAprovadoEOCancelamentoContaIsso() {
        UUID pedido = UUID.randomUUID();
        cobrar(pedido, 100, "DEMORAR").time(greaterThan(900L)).body("situacao", equalTo("APROVADA"));
        cobrar(pedido, 100, "DEMORAR").time(lessThan(900L));
        cancelar(pedido).body("situacao", equalTo("APROVADA"));
    }

    @Test
    void recusaCorpoInvalido() {
        cobrar(UUID.randomUUID(), 0, "APROVAR").statusCode(400);
        cobrar(UUID.randomUUID(), 1, "INVENTADO").statusCode(400);
    }
}
