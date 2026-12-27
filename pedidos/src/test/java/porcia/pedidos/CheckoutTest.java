package porcia.pedidos;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;
import porcia.comum.Nuvem;
import porcia.comum.evento.dto.ProdutoAlterado;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.estoque.actor.DefinirEstoqueActor;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.estoque.dominio.ConferenciaDoEstoque;
import porcia.pedidos.estoque.dominio.SaldoDoEstoque;
import porcia.pedidos.pedido.actor.ComprarActor;
import porcia.pedidos.pedido.actor.ReservarPedidoActor;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.EstadoDoPedido;
import porcia.pedidos.pedido.dominio.Visitante;
import porcia.pedidos.pedido.dto.CompraDTO;
import porcia.pedidos.produto.actor.AtualizarCopiaActor;
import porcia.pedidos.comum.sessao.PortaDaSessao;
import porcia.pedidos.comum.sessao.Sessao;

@QuarkusTest
@QuarkusTestResource(value = Nuvem.class, initArgs = @ResourceArg(name = "servico", value = "pedidos"))
class CheckoutTest {

    private static final String CHAVE = "chave-da-compra";

    @Inject
    Banco banco;
    @Inject
    AtualizarCopiaActor catalogo;
    @Inject
    IEstoqueDAO estoque;
    @Inject
    DefinirEstoqueActor definirEstoque;
    @Inject
    ICarrinhoDAO carrinhos;
    @Inject
    ComprarActor comprar;
    @Inject
    ReservarPedidoActor reservar;
    @Inject
    IPedidoDAO pedidos;

    @BeforeEach
    void abrir() {
        Loja.abrir(banco, catalogo, estoque, 50, 50);
    }

    private static <T> List<Future<T>> juntos(int quantos, java.util.function.IntFunction<Callable<T>> tarefa) throws InterruptedException {
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<T>> resultados = new ArrayList<>();
        try (var linhas = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < quantos; i++) {
                Callable<T> t = tarefa.apply(i);
                resultados.add(linhas.submit(() -> {
                    largada.await();
                    return t.call();
                }));
            }
            largada.countDown();
        }
        return resultados;
    }

    /** O critério da etapa: 500 compras simultâneas de 50 itens, metade com os produtos em ordem trocada no carrinho. */
    /** O erro está na segunda página, e a primeira já avisa. */
    @Test
    void conferenciaVemEmPaginasEAContaValeParaTodas() {
        banco.executar("insert into estoque (produto_id, inicial, disponivel) select 1000 + n, 1, 1 from generate_series(1, 500) n");
        banco.executar("update estoque set disponivel = 0, reservado = 1 where produto_id = 1500");
        int proximo = conferencia(0).statusCode(200).body("produtos", hasSize(500)).body("certo", equalTo(false)).extract().path("proximo");
        assertEquals(1498, proximo);
        conferencia(proximo).body("produtos.produtoId", equalTo(List.of(1499, 1500))).body("produtos.certo", equalTo(List.of(true, false)))
                .body("proximo", nullValue());
        conferencia(-1).statusCode(400);
    }

    private static ValidatableResponse conferencia(int depois) {
        return given().header("Authorization", "Bearer token-de-teste-da-administracao").queryParam("depois", depois).get("/api/v1/admin/conferencia").then();
    }

    @Test
    void quinhentasComprasDeCinquentaItensVendemCinquenta() throws Exception {
        List<String> sessoes = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            String cookie = "%064x".formatted(i + 1);
            Sessao s = new Sessao();
            s.definir(cookie);
            boolean inverso = i % 2 == 0;
            carrinhos.gravar(s.id(), new ItemCarrinho(inverso ? Loja.MEL : Loja.CAFE, 1, 1));
            carrinhos.gravar(s.id(), new ItemCarrinho(inverso ? Loja.CAFE : Loja.MEL, 1, 1));
            sessoes.add(cookie);
        }
        Map<String, Object> corpo = Map.of("email", "ana@exemplo.test", "totalCentavos", Loja.PRECO_CAFE + Loja.PRECO_MEL);
        List<Future<Integer>> respostas = juntos(500, i -> () -> given().header("Cookie", PortaDaSessao.COOKIE + "=" + sessoes.get(i))
                .header("Idempotency-Key", CHAVE).contentType("application/json").body(corpo).post("/api/v1/pedidos").statusCode());

        int criados = 0;
        int esgotados = 0;
        for (Future<Integer> r : respostas) {
            criados += r.get() == 201 ? 1 : 0;
            esgotados += r.get() == 409 ? 1 : 0;
        }
        assertEquals(50, criados);
        assertEquals(450, esgotados, "toda recusa é um 'esgotado', nunca um erro 500");
        assertEquals(new ConferenciaDoEstoque(new SaldoDoEstoque(Loja.CAFE, 50, 0, 0, 50), 0, 50, true), estoque.conferir(0, 500).get(0));
        assertEquals(new ConferenciaDoEstoque(new SaldoDoEstoque(Loja.MEL, 50, 0, 0, 50), 0, 50, true), estoque.conferir(0, 500).get(1));
        assertEquals(0, banco.buscar("select deadlocks from pg_stat_database where datname = current_database()", r -> r.getInt(1)).orElseThrow());
    }

    @Test
    void vinteChamadasComAMesmaChaveDevolvemUmPedido() throws Exception {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 2, Loja.PRECO_CAFE);
        List<Future<ComprarActor.Resultado>> resultados = juntos(20, i -> () -> comprar.executar(Loja.VISITANTE, sessao, CHAVE, Loja.compra(4000)));
        Set<UUID> ids = new HashSet<>();
        int novos = 0;
        for (Future<ComprarActor.Resultado> r : resultados) {
            ids.add(r.get().pedido().id());
            novos += r.get().novo() ? 1 : 0;
        }
        assertEquals(1, ids.size());
        assertEquals(1, novos);
        assertEquals(2, estoque.conferir(0, 500).get(0).saldo().vendido());
        assertTrue(carrinhos.ler(sessao).isEmpty());
    }

    @Test
    void mesmaChaveComOutroConteudoEhRecusada() {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        comprar.executar(Loja.VISITANTE, sessao, CHAVE, Loja.compra(Loja.PRECO_CAFE));
        ErroNegocio e = assertThrows(ErroNegocio.class, () -> comprar.executar(Loja.VISITANTE, sessao, CHAVE, new CompraDTO("outra@exemplo.test", Loja.PRECO_CAFE, null, null)));
        assertEquals("CHAVE_REUTILIZADA", e.codigo());
    }

    @Test
    void mesmaChaveEmOutraSessaoEhOutraCompra() {
        String ana = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        String bia = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        UUID daAna = comprar.executar(Loja.VISITANTE, ana, CHAVE, Loja.compra(Loja.PRECO_CAFE)).pedido().id();
        assertFalse(daAna.equals(comprar.executar(Loja.VISITANTE, bia, CHAVE, Loja.compra(Loja.PRECO_CAFE)).pedido().id()));
        assertTrue(pedidos.buscarDaSessao(daAna, bia).isEmpty(), "o pedido da Ana não existe para a Bia");
    }

    /** Falta um dos produtos: nada fica reservado, o carrinho continua e a mesma chave pode tentar de novo. */
    @Test
    void esgotadoDesfazTudo() {
        estoque.definirInicial(Loja.MEL, 0);
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 3, Loja.PRECO_CAFE);
        carrinhos.gravar(sessao, new ItemCarrinho(Loja.MEL, 1, Loja.PRECO_MEL));
        long total = 3L * Loja.PRECO_CAFE + Loja.PRECO_MEL;
        ErroNegocio e = assertThrows(ErroNegocio.class, () -> comprar.executar(Loja.VISITANTE, sessao, CHAVE, Loja.compra(total)));
        assertEquals("ESGOTADO", e.codigo());
        assertEquals(0, estoque.conferir(0, 500).get(0).saldo().reservado());
        assertEquals(2, carrinhos.ler(sessao).size());
        estoque.definirInicial(Loja.MEL, 1);
        assertTrue(comprar.executar(Loja.VISITANTE, sessao, CHAVE, Loja.compra(total)).novo());
        Loja.conferir(estoque);
    }

    @Test
    void naoCobraPrecoQueAPessoaNaoViu() {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        catalogo.executar(new ProdutoAlterado(Loja.CAFE, System.nanoTime(), "Café", 9900, 500, 700, true));
        ErroNegocio e = assertThrows(ErroNegocio.class, () -> comprar.executar(Loja.VISITANTE, sessao, CHAVE, Loja.compra(Loja.PRECO_CAFE)));
        assertEquals("TOTAL_MUDOU", e.codigo());
        assertEquals(9900L, e.detalhe().get("totalCentavos"));
        assertEquals(9900, comprar.executar(Loja.VISITANTE, sessao, CHAVE, Loja.compra(9900)).pedido().totalCentavos());
    }

    @Test
    void produtoForaDeLinhaNaoEhVendido() {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        catalogo.executar(new ProdutoAlterado(Loja.CAFE, System.nanoTime(), "Café", Loja.PRECO_CAFE, 500, 700, false));
        assertEquals("FORA_DE_LINHA", assertThrows(ErroNegocio.class, () -> comprar.executar(Loja.VISITANTE, sessao, CHAVE, Loja.compra(Loja.PRECO_CAFE))).codigo());
    }

    /** Confirmação e expiração disputando o mesmo pedido, muitas vezes: sempre uma das duas vale, nunca as duas. */
    @Test
    void mudancasDeEstadoSimultaneasValemUmaVez() throws Exception {
        for (int i = 0; i < 30; i++) {
            UUID id = reservar.executar(new Visitante("v", "v"), Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE), CHAVE, Loja.dados(Loja.compra(Loja.PRECO_CAFE))).pedido().id();
            AtomicInteger valeram = new AtomicInteger();
            juntos(2, n -> () -> pedidos.mudar(id, n == 0 ? EstadoDoPedido.CONFIRMADO : EstadoDoPedido.EXPIRADO, EstadoDoPedido.RESERVADO) && valeram.incrementAndGet() > 0);
            assertEquals(1, valeram.get());
        }
    }

    @Test
    void bancoRecusaContaQueNaoFecha() {
        assertThrows(Banco.FalhaNoBanco.class, () -> banco.executar("update estoque set disponivel = disponivel - 1 where produto_id = ?", (long) Loja.CAFE));
        assertThrows(Banco.FalhaNoBanco.class, () -> banco.executar("update estoque set vendido = vendido + 60, disponivel = disponivel - 60"));
    }

    @Test
    void estoqueSoDiminuiAteOQueJaSaiu() {
        reservar.executar(new Visitante("v", "v"), Loja.sessaoCom(carrinhos, Loja.CAFE, 5, Loja.PRECO_CAFE), CHAVE, Loja.dados(Loja.compra(10_000)));
        assertEquals(new SaldoDoEstoque(Loja.CAFE, 5, 0, 5, 0), estoque.definirInicial(Loja.CAFE, 5).orElseThrow());
        assertEquals("ESTOQUE_JA_SAIU", assertThrows(ErroNegocio.class, () -> definirEstoque.executar(Loja.CAFE, 4)).codigo());
    }

    @Test
    void apiMostraFaixaEProtegeAConferencia() {
        estoque.definirInicial(Loja.CAFE, 3);
        estoque.definirInicial(Loja.MEL, 0);
        given().queryParam("produto", Loja.CAFE, Loja.MEL, 999).get("/api/v1/disponibilidade").then().statusCode(200)
                .body("'101'", equalTo("ULTIMAS_UNIDADES")).body("'102'", equalTo("ESGOTADO")).body("size()", equalTo(2));
        given().get("/api/v1/disponibilidade").then().statusCode(400);
        given().get("/api/v1/admin/conferencia").then().statusCode(401);
        given().header("Authorization", "Bearer token-de-teste-da-administracao").get("/api/v1/admin/conferencia").then().statusCode(200)
                .body("certo", equalTo(true));
        given().header("Authorization", "Bearer token-de-teste-da-administracao").contentType("application/json").body(Map.of("inicial", 7))
                .put("/api/v1/admin/estoque/101").then().statusCode(200).body("disponivel", equalTo(7));
    }

    @Test
    void apiRecusaChaveEEmailInvalidos() {
        given().contentType("application/json").body(Map.of("email", "ana@exemplo.test", "totalCentavos", 1)).post("/api/v1/pedidos").then().statusCode(400);
        given().header("Idempotency-Key", CHAVE).contentType("application/json").body(Map.of("email", "sem-arroba", "totalCentavos", 1)).post("/api/v1/pedidos")
                .then().statusCode(400).body("codigo", equalTo("ENTRADA_INVALIDA")).body("detalhe.email", notNullValue());
        given().header("Idempotency-Key", CHAVE).contentType("application/json")
                .body(Map.of("email", "ana@exemplo.test", "totalCentavos", 1, "estado", "CONFIRMADO")).post("/api/v1/pedidos")
                .then().statusCode(400).body("detalhe.estado", equalTo("não aceito"));
        given().header("Idempotency-Key", CHAVE).contentType("application/json")
                .body(Map.of("email", "ana@exemplo.test", "totalCentavos", 1, "cenario", "OUTRO")).post("/api/v1/pedidos")
                .then().statusCode(400).body("detalhe.cenario", equalTo("não aceito"));
        given().header("Idempotency-Key", CHAVE).contentType("application/json").body(Map.of("email", "ana@exemplo.test", "totalCentavos", 1))
                .post("/api/v1/pedidos").then().statusCode(422).body("codigo", equalTo("CARRINHO_VAZIO"));
        given().get("/api/v1/pedidos/" + UUID.randomUUID()).then().statusCode(404);
    }
}
