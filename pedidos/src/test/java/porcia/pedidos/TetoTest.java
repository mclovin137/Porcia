package porcia.pedidos;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;
import porcia.comum.Nuvem;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.manutencao.actor.LimparVencidosActor;
import porcia.pedidos.pedido.actor.ComprarActor;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.UnidadesLevadas;
import porcia.pedidos.pedido.dominio.Visitante;
import porcia.pedidos.pedido.dto.CompraDTO;
import porcia.pedidos.pedido.dto.VisitanteDTO;
import porcia.pedidos.produto.actor.AtualizarCopiaActor;

/** O teto de unidades da loja pública: 20 por visitante e por dia, seja qual for a sessão. */
@QuarkusTest
@TestProfile(TetoTest.ComTeto.class)
@QuarkusTestResource(value = Nuvem.class, initArgs = @ResourceArg(name = "servico", value = "pedidos"))
class TetoTest {

    public static class ComTeto implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("porcia.visitante.teto", "20");
        }
    }

    private static final VisitanteDTO ANA = casa("a");
    private static final VisitanteDTO BIA = casa("b");

    private static VisitanteDTO casa(String letra) {
        return new VisitanteDTO(letra.repeat(64), letra.repeat(64));
    }

    @Inject
    LimparVencidosActor limpar;
    @Inject
    Banco banco;
    @Inject
    AtualizarCopiaActor catalogo;
    @Inject
    IEstoqueDAO estoque;
    @Inject
    ICarrinhoDAO carrinhos;
    @Inject
    ComprarActor comprar;
    @Inject
    IPedidoDAO pedidos;

    @BeforeEach
    void abrir() {
        Loja.abrir(banco, catalogo, estoque, 500, 500);
    }

    @Test
    void sessaoNovaNaoRendeMaisUnidades() {
        levar(ANA, 10, null);
        levar(ANA, 7, null);
        ErroNegocio erro = assertThrows(ErroNegocio.class, () -> levar(ANA, 4, null));
        assertEquals("TETO_DE_UNIDADES", erro.codigo());
        assertEquals(3L, erro.detalhe().get("restantes"));
        levar(ANA, 3, null);
        assertThrows(ErroNegocio.class, () -> levar(ANA, 1, null));
        levar(BIA, 10, null);
        assertEquals(470, disponivel());
        Loja.conferir(estoque);
    }

    /** O estoque fica preso até as doze compras se encontrarem. Sem a trava do visitante, todas já teriam lido saldo livre e passariam. */
    @Test
    void comprasSimultaneasRespeitamOTeto() throws Exception {
        List<Future<Boolean>> compras = new ArrayList<>();
        try (var linhas = Executors.newFixedThreadPool(12)) {
            QuarkusTransaction.requiringNew().run(() -> {
                banco.executar("update estoque set disponivel = disponivel");
                for (int i = 0; i < 12; i++) {
                    compras.add(linhas.submit(() -> coube(ANA, 10)));
                }
                await(() -> esperandoTrava() == 12);
            });
        }
        int aceitas = 0;
        for (Future<Boolean> compra : compras) {
            aceitas += compra.get() ? 1 : 0;
        }
        assertEquals(2, aceitas);
        assertEquals(480, disponivel());
        Loja.conferir(estoque);
    }

    private boolean coube(VisitanteDTO visitante, int quantidade) {
        try {
            levar(visitante, quantidade, null);
            return true;
        } catch (ErroNegocio e) {
            assertEquals("TETO_DE_UNIDADES", e.codigo());
            return false;
        }
    }

    /** Dentro de uma transação, o PostgreSQL congela essa visão; por isso o retrato é descartado antes. */
    private long esperandoTrava() {
        banco.buscar("select 1 from pg_stat_clear_snapshot()", r -> r.getInt(1));
        return banco.buscar("select count(*) from pg_stat_activity where datname = current_database() and wait_event_type = 'Lock'", r -> r.getLong(1))
                .orElseThrow();
    }

    private static void await(BooleanSupplier condicao) {
        long limite = System.nanoTime() + Duration.ofSeconds(4).toNanos();
        while (!condicao.getAsBoolean()) {
            assertTrue(System.nanoTime() < limite, "as compras não se encontraram");
            Thread.onSpinWait();
        }
    }

    @Test
    void oQueVoltouAoEstoqueNaoConta() {
        for (int i = 0; i < 3; i++) {
            levar(ANA, 10, Cenario.RECUSAR);
        }
        levar(ANA, 10, null);
        assertEquals(490, disponivel());
    }

    /** Pagamento lento ainda segura o estoque. */
    @Test
    void oQueEstaEmAnaliseConta() {
        levar(ANA, 10, Cenario.DEMORAR);
        levar(ANA, 10, Cenario.DEMORAR);
        assertThrows(ErroNegocio.class, () -> levar(ANA, 1, null));
    }

    /** Um contrato de IPv6 tem centenas de redes: juntas, elas levam no máximo o dobro. */
    @Test
    void trocarDeRedeNaMesmaVizinhancaTemFim() {
        int levadas = 0;
        for (int i = 0; i < 6; i++) {
            levadas += coube(new VisitanteDTO("%064x".formatted(i), "c".repeat(64)), 10) ? 10 : 0;
        }
        assertEquals(40, levadas);
        levar(BIA, 10, null);
    }

    @Test
    void oPeriodoPassaEAMarcaEhApagada() {
        levar(ANA, 10, null);
        levar(ANA, 10, null);
        banco.executar("update pedido set criado_em = now() - interval '25 hours'");
        levar(ANA, 10, null);
        limpar.executar();
        assertEquals(new UnidadesLevadas(10, 10), pedidos.unidadesLevadas(new Visitante(ANA.marca(), ANA.vizinhanca()), Duration.ofDays(30)));
    }

    @Test
    void semMarcaValidaTodosDividemOMesmoTeto() {
        pedir(null, 10).statusCode(201);
        pedir(new VisitanteDTO("marca inventada", "b".repeat(64)), 10).statusCode(201);
        pedir(null, 1).statusCode(409).body("codigo", equalTo("TETO_DE_UNIDADES")).body("detalhe.teto", equalTo(20));
        pedir(ANA, 1).statusCode(201);
    }

    private void levar(VisitanteDTO visitante, int quantidade, Cenario cenario) {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, quantidade, Loja.PRECO_CAFE);
        comprar.executar(visitante, sessao, UUID.randomUUID().toString(),
                new CompraDTO("ana@exemplo.test", (long) quantidade * Loja.PRECO_CAFE, cenario, null));
    }

    private io.restassured.response.ValidatableResponse pedir(VisitanteDTO marca, int quantidade) {
        String cookie = given().contentType("application/json").body(Map.of("quantidade", quantidade)).put("/api/v1/carrinho/itens/" + Loja.CAFE)
                .then().statusCode(200).extract().cookie("porcia_sessao");
        var pedido = given().contentType("application/json").cookie("porcia_sessao", cookie).header("Idempotency-Key", UUID.randomUUID().toString());
        return (marca == null ? pedido : pedido.header("X-Porcia-Visitante", marca.marca()).header("X-Porcia-Vizinhanca", marca.vizinhanca()))
                .body(Map.of("email", "ana@exemplo.test", "totalCentavos", quantidade * Loja.PRECO_CAFE)).post("/api/v1/pedidos").then();
    }

    private int disponivel() {
        return estoque.disponiveis(List.of((long) Loja.CAFE)).get((long) Loja.CAFE);
    }
}
