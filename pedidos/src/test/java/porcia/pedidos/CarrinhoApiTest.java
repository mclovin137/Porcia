package porcia.pedidos;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import porcia.comum.Nuvem;
import porcia.comum.evento.dto.EventoDTO;
import porcia.comum.evento.dto.ProdutoAlterado;
import porcia.comum.evento.integracao.PublicadorSqs;
import porcia.pedidos.produto.actor.AtualizarCopiaActor;
import porcia.pedidos.produto.dao.IProdutoCopiaDAO;
import porcia.pedidos.comum.sessao.PortaDaSessao;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

@QuarkusTest
@QuarkusTestResource(value = Nuvem.class, initArgs = @ResourceArg(name = "servico", value = "pedidos"))
class CarrinhoApiTest {

    @Inject
    AtualizarCopiaActor catalogo;
    @Inject
    IProdutoCopiaDAO copia;
    @Inject
    ObjectMapper json;

    @BeforeEach
    void produtos() {
        long versao = System.nanoTime();
        catalogo.executar(new ProdutoAlterado(1, versao, "Café", 2000, 500, 700, true));
        catalogo.executar(new ProdutoAlterado(2, versao, "Mel", 3500, 500, 700, true));
        catalogo.executar(new ProdutoAlterado(3, versao, "Fora de linha", 100, 1, 1, false));
    }

    static String novaSessao() {
        return given().get("/api/v1/carrinho").then().statusCode(200).header("Set-Cookie", containsString("HttpOnly"))
                .header("Set-Cookie", containsString("Secure"))
                .extract().header("Set-Cookie").split("[=;]")[1];
    }

    private static RequestSpecification com(String sessao) {
        return given().header("Cookie", PortaDaSessao.COOKIE + "=" + sessao).contentType("application/json");
    }

    @Test
    void carrinhoEhDaSessao() {
        String ana = novaSessao();
        String bia = novaSessao();
        com(ana).body(Map.of("quantidade", 2)).put("/api/v1/carrinho/itens/1").then().statusCode(200).body("totalCentavos", equalTo(4000));
        com(ana).body(Map.of("quantidade", 1)).put("/api/v1/carrinho/itens/2").then().body("itens", hasSize(2)).body("totalCentavos", equalTo(7500));
        com(bia).get("/api/v1/carrinho").then().body("itens", hasSize(0));
        com(ana).delete("/api/v1/carrinho/itens/1").then().body("itens.nome", equalTo(List.of("Mel")));
    }

    @Test
    void cookieInventadoOuForaDoFormatoGanhaSessaoNova() {
        com("admin").get("/api/v1/carrinho").then().statusCode(200).header("Set-Cookie", containsString(PortaDaSessao.COOKIE));
        com("a".repeat(64)).get("/api/v1/carrinho").then().header("Set-Cookie", nullValue());
    }

    @Test
    void recusaQuantidadeEProdutoInvalidos() {
        String s = novaSessao();
        com(s).body(Map.of("quantidade", 11)).put("/api/v1/carrinho/itens/1").then().statusCode(400);
        com(s).body(Map.of("quantidade", 0)).put("/api/v1/carrinho/itens/1").then().statusCode(400);
        com(s).body(Map.of("quantidade", 1)).put("/api/v1/carrinho/itens/3").then().statusCode(404);
        com(s).body(Map.of("quantidade", 1)).put("/api/v1/carrinho/itens/999").then().statusCode(404);
    }

    @Test
    void avisaQueOPrecoMudou() {
        String s = novaSessao();
        com(s).body(Map.of("quantidade", 1)).put("/api/v1/carrinho/itens/1").then().body("itens[0].precoAnterior", nullValue());
        catalogo.executar(new ProdutoAlterado(1, System.nanoTime(), "Café", 1500, 500, 700, true));
        com(s).get("/api/v1/carrinho").then().body("itens[0].precoCentavos", equalTo(1500)).body("itens[0].precoAnterior", equalTo(2000))
                .body("totalCentavos", equalTo(1500));
    }

    @Test
    void eventoAtrasadoNaoVoltaOPreco() {
        catalogo.executar(new ProdutoAlterado(50, 5, "Chá", 900, 1, 1, true));
        catalogo.executar(new ProdutoAlterado(50, 4, "Chá", 100, 1, 1, true));
        assertEquals(900, copia.buscar(List.of(50L)).get(50L).precoCentavos());
    }

    @Test
    void mudancaDoCatalogoChegaPelaFila() throws Exception {
        String[] chave = Nuvem.chave("catalogo");
        SqsClient sqs = SqsClient.builder().endpointOverride(java.net.URI.create(Nuvem.endereco())).region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(chave[0], chave[1]))).build();
        String corpo = json.writeValueAsString(new ProdutoAlterado(60, 1, "Sal", 300, 1000, 900, true));
        new PublicadorSqs(sqs, json, "porcia-produtos").publicar(List.of(new EventoDTO(UUID.randomUUID(), "ProdutoAlterado", corpo)));
        long limite = System.nanoTime() + 15_000_000_000L;
        while (copia.buscar(List.of(60L)).isEmpty() && System.nanoTime() < limite) {
            Thread.sleep(100);
        }
        assertTrue(copia.buscar(List.of(60L)).containsKey(60L), "o evento deveria ter chegado");
    }

    /** Um catálogo mais novo pode mandar um campo que esta versão ainda não conhece. */
    @Test
    void eventoComCampoNovoEhAceito() {
        String corpo = "{\"produtoId\":71,\"versao\":1,\"nome\":\"Granola\",\"precoCentavos\":900,\"pesoGramas\":500,\"volumeCm3\":900,"
                + "\"ativo\":true,\"cor\":\"azul\"}";
        given().header("Authorization", "Bearer token-de-teste-dos-eventos").contentType("application/json")
                .body(List.of(Map.of("id", UUID.randomUUID(), "tipo", "ProdutoAlterado", "corpo", corpo, "origem", "nova"))).post("/interno/eventos")
                .then().statusCode(204);
        assertTrue(copia.buscar(List.of(71L)).containsKey(71L));
    }

    @Test
    void entradaInternaExigeToken() throws Exception {
        String corpo = json.writeValueAsString(List.of(new EventoDTO(UUID.randomUUID(), "ProdutoAlterado",
                json.writeValueAsString(new ProdutoAlterado(70, 1, "Aveia", 700, 500, 900, true)))));
        given().contentType("application/json").body(corpo).post("/interno/eventos").then().statusCode(401);
        given().header("Authorization", "Bearer token-de-teste-da-administracao").contentType("application/json").body(corpo).post("/interno/eventos").then()
                .statusCode(401);
        given().header("Authorization", "Bearer token-de-teste-dos-eventos").contentType("application/json").body(corpo).post("/interno/eventos").then()
                .statusCode(204);
        assertTrue(copia.buscar(List.of(70L)).containsKey(70L));
    }
}
