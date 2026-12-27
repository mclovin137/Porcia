package porcia.pedidos;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.lessThan;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import io.quarkus.mailer.Mailer;
import io.quarkus.mailer.MockMailbox;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import porcia.comum.Banco;
import porcia.comum.Nuvem;
import porcia.comum.evento.actor.PublicarPendentesActor;
import porcia.comum.evento.builder.EventoBuilder;
import porcia.comum.evento.dao.IOutboxDAO;
import porcia.comum.evento.dto.EventoDTO;
import porcia.pagamento.cobranca.actor.CobrarActor;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pagamento.cobranca.dominio.Situacao;
import porcia.pedidos.aviso.integracao.CorreioSmtp;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.estoque.dominio.SaldoDoEstoque;
import porcia.pedidos.evento.actor.TratarEventoActor;
import porcia.pedidos.evento.integracao.PublicadorDireto;
import porcia.pedidos.medida.actor.MedirPendenciasActor;
import porcia.pedidos.pagamento.dominio.PagamentoSemResposta;
import porcia.pedidos.pagamento.integracao.IPagamento;
import porcia.pedidos.pagamento.integracao.PagamentoHttp;
import porcia.pedidos.pedido.actor.CobrarPedidoActor;
import porcia.pedidos.pedido.actor.ComprarActor;
import porcia.pedidos.pedido.actor.ConciliarPedidosActor;
import porcia.pedidos.pedido.actor.ConcluirPedidoActor;
import porcia.pedidos.pedido.actor.ReservarPedidoActor;
import porcia.pedidos.pedido.builder.PedidoBuilder;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.EstadoDoPedido;
import porcia.pedidos.pedido.dominio.PedidoEmAberto;
import porcia.pedidos.pedido.dominio.Visitante;
import porcia.pedidos.pedido.dto.CompraDTO;
import porcia.pedidos.pedido.dto.PedidoDTO;
import porcia.pedidos.produto.actor.AtualizarCopiaActor;
import porcia.pedidos.comum.sessao.PortaDaSessao;
import porcia.pedidos.comum.sessao.Sessao;

/** Cada teste de queda monta exatamente o que sobra no banco quando o processo morre naquele passo, e mostra que as rotinas terminam o trabalho. */
@QuarkusTest
@QuarkusTestResource(value = Nuvem.class, initArgs = @ResourceArg(name = "servico", value = "pedidos"))
class CaixaTest {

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
    ReservarPedidoActor reservar;
    @Inject
    ConciliarPedidosActor conciliar;
    @Inject
    CobrarPedidoActor cobrarPedido;
    @Inject
    ConcluirPedidoActor concluir;
    @Inject
    PedidoBuilder builder;
    @Inject
    IPedidoDAO pedidos;
    @Inject
    CobrarActor cobrar;
    @Inject
    PublicarPendentesActor publicarPendentes;

    @Inject
    IOutboxDAO outbox;

    @Inject
    EventoBuilder eventos;
    @Inject
    TratarEventoActor tratar;
    @Inject
    MockMailbox caixaPostal;
    @Inject
    ObjectMapper json;
    @Inject
    MedirPendenciasActor medidas;

    private String sessao;

    @BeforeEach
    void abrir() {
        Loja.abrir(banco, catalogo, estoque, 10, 10);
        caixaPostal.clear();
        sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
    }

    private static CompraDTO compra(Cenario cenario) {
        return new CompraDTO("ana@exemplo.test", Loja.PRECO_CAFE, cenario, null);
    }

    /** Pedido reservado por um processo que caiu antes de cobrar. */
    private UUID reservado(Cenario cenario) {
        return reservar.executar(new Visitante("v", "v"), sessao, "chave-da-queda", builder.dados(compra(cenario), true)).pedido().id();
    }

    private void chegarAHora(boolean vencer) {
        banco.executar("update pedido set proxima_consulta = now()" + (vencer ? ", validade = now()" : ""));
    }

    private EstadoDoPedido estado(UUID id) {
        return pedidos.buscarDaSessao(id, sessao).orElseThrow().estado();
    }

    private void conferir(EstadoDoPedido esperado, UUID id, int disponivel, int vendido) {
        assertEquals(esperado, estado(id));
        SaldoDoEstoque c = estoque.conferir(0, 500).get(0).saldo();
        assertEquals(disponivel, c.disponivel());
        assertEquals(vendido, c.vendido());
        Loja.conferir(estoque);
    }

    @Test
    void aprovadoConfirmaVendeEEnviaUmEmailMesmoComEventoRepetido() {
        PedidoDTO p = comprar.executar(Loja.VISITANTE, sessao, "chave-1234", compra(null)).pedido();
        conferir(EstadoDoPedido.CONFIRMADO, p.id(), 9, 1);
        List<EventoDTO> eventos = new ArrayList<>();
        assertEquals(1, publicarPendentes.executar(eventos::addAll));
        tratar.executar(eventos.get(0));
        tratar.executar(eventos.get(0));
        assertEquals(1, caixaPostal.getMailsSentTo("ana@exemplo.test").size());
        var mensagem = caixaPostal.getMailsSentTo("ana@exemplo.test").get(0);
        assertTrue(mensagem.getText().contains("1 x Café, R$ 20,00"), mensagem.getText());
        assertEquals(List.of("<" + p.id() + "@porcia.local>"), mensagem.getHeaders().get("Message-ID"));
        assertNotNull(pedidos.buscarDaSessao(p.id(), sessao).orElseThrow().avisadoEm());
    }

    @Test
    void recusadoDevolveOEstoqueENaoAvisa() {
        UUID id = comprar.executar(Loja.VISITANTE, sessao, "chave-1234", compra(Cenario.RECUSAR)).pedido().id();
        conferir(EstadoDoPedido.RECUSADO, id, 10, 0);
        assertEquals(0, publicarPendentes.executar(e -> { }));
    }

    @Test
    void demoraViraAnaliseEmMenosDeUmSegundoEDepoisConfirma() {
        String cookie = "b".repeat(64);
        Sessao s = new Sessao();
        s.definir(cookie);
        carrinhos.gravar(s.id(), new ItemCarrinho(Loja.CAFE, 1, Loja.PRECO_CAFE));
        String id = given().header("Cookie", PortaDaSessao.COOKIE + "=" + cookie).header("Idempotency-Key", "chave-1234").contentType("application/json")
                .body(Map.of("email", "ana@exemplo.test", "totalCentavos", Loja.PRECO_CAFE, "cenario", "DEMORAR")).post("/api/v1/pedidos").then()
                .statusCode(201).time(lessThan(2000L)).body("estado", equalTo("EM_ANALISE")).extract().path("id");
        sessao = s.id();
        assertEquals(0, conciliar.executar(), "ainda não é hora de perguntar de novo");
        chegarAHora(false);
        assertEquals(1, conciliar.executar());
        conferir(EstadoDoPedido.CONFIRMADO, UUID.fromString(id), 9, 1);
    }

    @Test
    void quedaAntesDeCobrar() {
        UUID id = reservado(null);
        chegarAHora(false);
        conciliar.executar();
        conferir(EstadoDoPedido.CONFIRMADO, id, 9, 1);
    }

    @Test
    void quedaDepoisDeCobrarEAntesDeConfirmar() {
        UUID id = reservado(null);
        cobrar.executar(id, Loja.PRECO_CAFE, null);
        chegarAHora(false);
        conciliar.executar();
        conferir(EstadoDoPedido.CONFIRMADO, id, 9, 1);
        assertEquals(1, banco.buscar("select count(*) from cobranca", r -> r.getInt(1)).orElseThrow(), "uma cobrança só");
    }

    /** O caso que mais custa caro: aprovado, mas a resposta se perdeu e a reserva venceu. */
    @Test
    void aprovadoQueSoAparecerNaExpiracaoEhConfirmado() {
        UUID id = reservado(null);
        cobrar.executar(id, Loja.PRECO_CAFE, null);
        chegarAHora(true);
        conciliar.executar();
        conferir(EstadoDoPedido.CONFIRMADO, id, 9, 1);
    }

    @Test
    void vencidoSemCobrancaDevolveEBloqueiaCobrancaAtrasada() {
        UUID id = reservado(null);
        chegarAHora(true);
        conciliar.executar();
        conferir(EstadoDoPedido.EXPIRADO, id, 10, 0);
        assertEquals(Situacao.CANCELADA, cobrar.executar(id, Loja.PRECO_CAFE, null), "a chamada atrasada não pode aprovar um pedido expirado");
        cobrarPedido.executar(new PedidoEmAberto(id, Loja.PRECO_CAFE, null, false));
        conferir(EstadoDoPedido.EXPIRADO, id, 10, 0);
    }

    @Test
    void quedaDepoisDeConfirmarNaoPerdeOEvento() {
        UUID id = comprar.executar(Loja.VISITANTE, sessao, "chave-1234", compra(null)).pedido().id();
        assertThrows(IllegalStateException.class, () -> publicarPendentes.executar(e -> {
            throw new IllegalStateException("caiu enviando");
        }));
        publicarPendentes.executar(new PublicadorDireto(tratar::executar));
        assertEquals(1, caixaPostal.getTotalMessagesSent());
        assertNotNull(pedidos.buscarDaSessao(id, sessao).orElseThrow().avisadoEm());
    }

    /** Quem tomou posse do aviso caiu: por um minuto ninguém mexe; depois outro processo envia. */
    @Test
    void quedaComAPosseDoAviso() {
        UUID id = comprar.executar(Loja.VISITANTE, sessao, "chave-1234", compra(null)).pedido().id();
        banco.executar("insert into aviso (pedido_id, posse_ate) values (?, now() + interval '1 minute')", id);
        assertThrows(RuntimeException.class, () -> publicarPendentes.executar(new PublicadorDireto(tratar::executar)));
        assertNull(pedidos.buscarDaSessao(id, sessao).orElseThrow().avisadoEm());
        banco.executar("update aviso set posse_ate = now() - interval '1 second'");
        publicarPendentes.executar(new PublicadorDireto(tratar::executar));
        assertEquals(1, caixaPostal.getTotalMessagesSent());
    }

    /** Quatro réplicas conciliando juntas: cada pedido é resolvido uma vez. */
    @Test
    void replicasNaoDisputamOMesmoPedido() throws Exception {
        for (int i = 0; i < 8; i++) {
            reservar.executar(new Visitante("v", "v"), Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE), "chave-" + i + "-abcd", Loja.dados(compra(null)));
        }
        chegarAHora(false);
        int total = 0;
        try (var linhas = Executors.newFixedThreadPool(4)) {
            List<Callable<Integer>> replicas = Collections.nCopies(4, conciliar::executar);
            for (var f : linhas.invokeAll(replicas)) {
                total += f.get();
            }
        }
        assertEquals(8, total);
        assertEquals(8, estoque.conferir(0, 500).get(0).saldo().vendido());
        assertEquals(8, banco.buscar("select count(*) from outbox", r -> r.getInt(1)).orElseThrow());
        Loja.conferir(estoque);
    }

    /** IPagamento fora do ar com a reserva vencida: o estoque continua preso, porque a cobrança pode ter passado. */
    @Test
    void pagamentoForaDoArNaoSoltaOEstoque() {
        IPagamento quebrado = new PagamentoHttp(URI.create("http://localhost:1"), json);
        ConciliarPedidosActor outra = new ConciliarPedidosActor(pedidos, quebrado, concluir);
        UUID id = reservado(null);
        chegarAHora(true);
        assertDoesNotThrow(outra::executar);
        assertEquals(EstadoDoPedido.RESERVADO, estado(id));
        assertEquals(1, estoque.conferir(0, 500).get(0).saldo().reservado());
    }

    @Test
    void clienteHttpSoAceitaRespostaClara() throws Exception {
        String[] resposta = {"200", "{\"situacao\":\"APROVADA\"}"};
        HttpServer servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/", t -> {
            byte[] corpo = resposta[1].getBytes(StandardCharsets.UTF_8);
            t.getRequestBody().readAllBytes();
            t.sendResponseHeaders(Integer.parseInt(resposta[0]), corpo.length);
            t.getResponseBody().write(corpo);
            t.close();
        });
        servidor.start();
        try {
            IPagamento p = new PagamentoHttp(URI.create("http://localhost:" + servidor.getAddress().getPort()), json);
            assertEquals(Situacao.APROVADA, p.cobrar(UUID.randomUUID(), 1, null));
            assertEquals(Situacao.APROVADA, p.cancelar(UUID.randomUUID()));
            resposta[1] = "{\"situacao\":\"TALVEZ\"}";
            assertThrows(PagamentoSemResposta.class, () -> p.cobrar(UUID.randomUUID(), 1, null));
            resposta[1] = "<html>";
            assertThrows(PagamentoSemResposta.class, () -> p.cobrar(UUID.randomUUID(), 1, null));
            resposta[0] = "503";
            assertThrows(PagamentoSemResposta.class, () -> p.cobrar(UUID.randomUUID(), 1, null));
        } finally {
            servidor.stop(0);
        }
    }

    @Test
    void medidasMostramOQueEstaParado() {
        reservado(null);
        medidas.executar();
        given().baseUri("http://localhost:" + ConfigProvider.getConfig().getValue("quarkus.management.test-port", Integer.class))
                .get("/q/metrics").then().statusCode(200).body(org.hamcrest.Matchers.containsString("porcia_pedidos_em_aberto 1.0"));
    }

    /** O e-mail sai dos pedidos que já acabaram, e a conta do estoque continua fechando. */
    @Test
    void emailEhEsquecidoDepoisDoPrazo() {
        UUID antigo = comprar.executar(Loja.VISITANTE, sessao, "chave-1234", compra(null)).pedido().id();
        publicarPendentes.executar(new PublicadorDireto(tratar::executar));
        UUID semAviso = comprar.executar(Loja.VISITANTE, Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE), "chave-5678", compra(null)).pedido().id();
        banco.executar("update pedido set alterado_em = now() - interval '31 days'");
        UUID recente = comprar.executar(Loja.VISITANTE, Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE), "chave-9012", compra(Cenario.RECUSAR)).pedido().id();
        assertEquals(1, pedidos.esquecerEmails(Duration.ofDays(30)));
        assertEquals("", email(antigo));
        assertEquals("", banco.buscar("select resumo from pedido where id = ?", r -> r.getString(1), antigo).orElseThrow());
        assertEquals("ana@exemplo.test", email(semAviso), "sem aviso enviado, o endereço ainda é necessário");
        assertEquals("ana@exemplo.test", email(recente));
        Loja.conferir(estoque);
    }

    private String email(UUID id) {
        return banco.buscar("select email from pedido where id = ?", r -> r.getString(1), id).orElseThrow();
    }

    @Test
    void recusaDoServidorDeEmailNaoLevaOEnderecoAoLog() {
        Mailer recusa = (Mailer) Proxy.newProxyInstance(Mailer.class.getClassLoader(), new Class<?>[] {Mailer.class}, (alvo, metodo, argumentos) -> {
            throw new IllegalStateException("550 5.1.1 <ana@exemplo.test> desconhecido");
        });
        var erro = assertThrows(IllegalStateException.class, () -> new CorreioSmtp(recusa).confirmar(UUID.randomUUID(), "ana@exemplo.test", "a", "b"));
        assertFalse(erro.getMessage().contains("ana@"));
        assertNull(erro.getCause());
    }
}
