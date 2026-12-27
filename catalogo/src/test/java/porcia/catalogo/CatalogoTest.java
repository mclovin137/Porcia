package porcia.catalogo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import porcia.catalogo.foto.dominio.Imagem;
import porcia.catalogo.foto.integracao.ArmazemDeFotosEstaticas;
import porcia.catalogo.produto.actor.ListarVitrineActor;
import porcia.catalogo.produto.service.VitrineService;
import porcia.comum.Banco;
import porcia.comum.Nuvem;
import porcia.comum.evento.actor.PublicarPendentesActor;
import porcia.comum.evento.dto.EventoDTO;

@QuarkusTest
@QuarkusTestResource(Nuvem.class)
class CatalogoTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    private static final HttpClient NAVEGADOR = HttpClient.newHttpClient();

    @Inject
    Banco banco;
    @Inject
    PublicarPendentesActor publicarPendentes;
    @Inject
    ListarVitrineActor vitrine;

    @BeforeEach
    void limpar() {
        banco.executar("delete from produto");
        banco.executar("delete from outbox");
        vitrine.esquecer();
    }

    private static RequestSpecification admin() {
        return given().header("Authorization", "Bearer token-de-teste-da-administracao").contentType("application/json");
    }

    private static int cadastrar(String nome, int preco) {
        return admin().body(Map.of("nome", nome, "precoCentavos", preco, "pesoGramas", 500, "volumeCm3", 700)).post("/api/v1/admin/produtos")
                .then().statusCode(201).extract().path("id");
    }

    @ParameterizedTest
    @ValueSource(strings = {"acucar", "AÇÚCAR", "  açucar  ", "mascavo"})
    void buscaIgnoraAcentoCaixaEEspaco(String termo) {
        cadastrar("Açúcar mascavo", 1290);
        cadastrar("Café coado", 2490);
        given().queryParam("busca", termo).get("/api/v1/produtos").then().statusCode(200).body("itens.nome", contains("Açúcar mascavo"));
    }

    @Test
    void curingaDigitadoNaBuscaEhSoTexto() {
        cadastrar("Café", 1000);
        given().queryParam("busca", "%").get("/api/v1/produtos").then().body("itens", hasSize(0));
        given().queryParam("busca", "_af").get("/api/v1/produtos").then().body("itens", hasSize(0));
        given().urlEncodingEnabled(false).get("/api/v1/produtos?busca=%00").then().statusCode(400).body("codigo", equalTo("ENTRADA_INVALIDA"));
    }

    @Test
    void vitrinePagina() {
        for (int i = 0; i < VitrineService.POR_PAGINA + 1; i++) {
            cadastrar("Chá %02d".formatted(i), 900);
        }
        given().get("/api/v1/produtos").then().body("itens", hasSize(VitrineService.POR_PAGINA)).body("temMais", equalTo(true));
        given().queryParam("pagina", 1).get("/api/v1/produtos").then().body("itens.nome", contains("Chá 24")).body("temMais", equalTo(false));
        given().queryParam("pagina", -1).get("/api/v1/produtos").then().statusCode(400);
    }

    @Test
    void fotoAbreMesmoComAPaginaNoFimDoCacheEVenceDepois() throws Exception {
        int id = cadastrar("Mel", 3200);
        admin().contentType("image/png").body(PNG).put("/api/v1/admin/produtos/" + id + "/foto").then().statusCode(204);

        String primeira = fotoNaVitrine();
        Thread.sleep(1700);
        assertEquals(primeira, fotoNaVitrine(), "a segunda leitura deveria vir do cache");
        Thread.sleep(1000);   // página de quase 2 s no servidor, guardada mais 1 s no navegador
        HttpResponse<byte[]> foto = abrir(primeira);
        assertEquals(200, foto.statusCode());
        assertArrayEquals(PNG, foto.body());
        assertEquals(403, abrir(primeira.substring(0, primeira.indexOf('?'))).statusCode(), "sem assinatura não abre");
        Thread.sleep(4500);
        assertEquals(403, abrir(primeira).statusCode(), "o endereço antigo tem de vencer");
        assertEquals(200, abrir(fotoNaVitrine()).statusCode(), "a vitrine já oferece um endereço novo");
    }

    private static String fotoNaVitrine() {
        return given().get("/api/v1/produtos").then().statusCode(200).header("Cache-Control", "private, max-age=1").extract().path("itens[0].foto");
    }

    private static HttpResponse<byte[]> abrir(String endereco) throws Exception {
        return NAVEGADOR.send(HttpRequest.newBuilder(URI.create(endereco)).build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    @Test
    void recusaFotoQueNaoEhFoto() {
        int id = cadastrar("Sal", 300);
        admin().contentType("image/png").body("<svg onload='alert(1)'/>".getBytes()).put("/api/v1/admin/produtos/" + id + "/foto").then().statusCode(415)
                .body("codigo", equalTo("FOTO_INVALIDA"));
        var grande = new ByteArrayOutputStream();
        grande.writeBytes(PNG);
        grande.writeBytes(new byte[Imagem.MAXIMO]);
        admin().contentType("image/png").body(grande.toByteArray()).put("/api/v1/admin/produtos/" + id + "/foto").then().statusCode(413);
        admin().contentType("image/png").body(PNG).put("/api/v1/admin/produtos/999999/foto").then().statusCode(404);
    }

    @Test
    void administracaoExigeToken() {
        given().contentType("application/json").body("{}").post("/api/v1/admin/produtos").then().statusCode(401);
        given().header("Authorization", "Bearer errado").contentType("application/json").body("{}").post("/api/v1/admin/produtos").then().statusCode(401);
        admin().body(Map.of("nome", "", "precoCentavos", 0)).post("/api/v1/admin/produtos").then().statusCode(400);
    }

    @Test
    void produtoInativoSaiDaVitrineEMudancaGeraEvento() {
        int id = cadastrar("Farinha", 800);
        given().get("/api/v1/produtos/" + id).then().body("nome", equalTo("Farinha"));
        admin().body(Map.of("nome", "Farinha", "precoCentavos", 850, "pesoGramas", 1000, "volumeCm3", 1400, "ativo", false))
                .put("/api/v1/admin/produtos/" + id).then().statusCode(200).body("versao", equalTo(2));
        given().get("/api/v1/produtos/" + id).then().statusCode(404);
        given().get("/api/v1/produtos").then().body("itens", hasSize(0));

        List<EventoDTO> recebidos = new ArrayList<>();
        assertEquals(2, publicarPendentes.executar(recebidos::addAll));
        assertTrue(recebidos.get(0).corpo().contains("\"versao\":1"));
        assertTrue(recebidos.get(1).corpo().contains("\"precoCentavos\":850") && recebidos.get(1).corpo().contains("\"ativo\":false"));
        assertEquals(0, publicarPendentes.executar(recebidos::addAll), "evento entregue não sai de novo");
    }

    /** A correlação é o id do evento: com ela, o registro do catálogo leva à inbox de pedidos. */
    @Test
    void mudancaDeProdutoFicaRegistradaComOIdDoEvento() {
        int id = cadastrar("Canela", 600);
        admin().contentType("image/png").body(PNG).put("/api/v1/admin/produtos/" + id + "/foto").then().statusCode(204);
        assertEquals(List.of("PRODUTO_CRIADO", "FOTO_TROCADA"),
                banco.listar("select acao from registro where alvo = ? order by id", r -> r.getString(1), "produto " + id));
        assertTrue(banco.buscar("select 1 from registro join outbox on outbox.id = correlacao where alvo = ?", r -> true, "produto " + id).isPresent());
    }

    @Test
    void eventoContinuaPendenteQuandoODestinoFalha() {
        cadastrar("Aveia", 700);
        assertThrows(RuntimeException.class, () -> publicarPendentes.executar(e -> {
            throw new IllegalStateException("fila fora do ar");
        }));
        List<EventoDTO> recebidos = new ArrayList<>();
        assertEquals(1, publicarPendentes.executar(recebidos::addAll));
        assertEquals("ProdutoAlterado", recebidos.get(0).tipo());
    }

    @Test
    void partidaRecusaCacheMaiorQueAFoto() {
        assertThrows(IllegalStateException.class, () -> new VitrineService().conferirPrazos(Duration.ofMinutes(6), Duration.ofMinutes(10)));
        assertDoesNotThrow(() -> new VitrineService().conferirPrazos(Duration.ofSeconds(75), Duration.ofMinutes(10)));
    }

    @Test
    void fotoEstaticaNaoVence() {
        assertEquals("/fotos/a.webp", new ArmazemDeFotosEstaticas("/fotos/").endereco("produtos/1/a.webp"));
        given().get("/api/v1/produtos").then().header("Cache-Control", startsWith("private"));
    }
}
