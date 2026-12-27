package porcia.pedidos;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.comum.Nuvem;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.fila.actor.ConsultarLugarActor;
import porcia.pedidos.frete.actor.CotarFreteActor;
import porcia.pedidos.frete.dominio.Carga;
import porcia.pedidos.frete.dominio.Frete;
import porcia.pedidos.frete.integracao.ITransporte;
import porcia.pedidos.frete.integracao.TransportePorTabela;
import porcia.pedidos.pedido.actor.ComprarActor;
import porcia.pedidos.pedido.dto.CompraDTO;
import porcia.pedidos.pedido.dto.PedidoDTO;
import porcia.pedidos.produto.actor.AtualizarCopiaActor;
import porcia.pedidos.comum.sessao.PortaDaSessao;
import porcia.pedidos.comum.sessao.Sessao;

/** Etapa 7: fila de entrada e frete pelo Ariel, os dois ligados. */
@QuarkusTest
@QuarkusTestResource(value = ArielFalso.class, restrictToAnnotatedClass = true)
@QuarkusTestResource(value = Nuvem.class, initArgs = @ResourceArg(name = "servico", value = "pedidos"))
class ExtensoesTest {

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
    ConsultarLugarActor fila;
    @Inject
    CotarFreteActor fretes;
    @ConfigProperty(name = "porcia.frete.ariel.url")
    String urlDoAriel;

    private String ariel(String caminho) {
        return given().baseUri(urlDoAriel).get(caminho).asString();
    }

    @BeforeEach
    void abrir() {
        Loja.abrir(banco, catalogo, estoque, 50, 50);
        ariel("/_estado?fora=false");
        banco.executar("delete from frete_cotado");
        filaCom(1000);
    }

    /** Deixa a fila vazia, com {@code vagas} liberadas para quem chegar agora. */
    private void filaCom(int vagas) {
        banco.executar("delete from fila");
        banco.executar("update fila_ritmo set liberados = (select last_value from fila_numero) + ?, medido_em = now() + interval '1 hour'", vagas);
    }

    private static CompraDTO para(String uf, long total) {
        return new CompraDTO("ana@exemplo.test", total, null, uf);
    }

    @Test
    void freteEntraNoTotalEOValorVistoValeMesmoComOArielForaDoAr() {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        int antes = Integer.parseInt(ariel("/_cotacoes"));
        assertEquals(new Frete(1800, 4, "Rota Sul"), fretes.executar(sessao, "MG", carrinhos.ler(sessao)));
        ariel("/_estado?fora=true");
        assertEquals("TOTAL_MUDOU", assertThrows(ErroNegocio.class, () -> comprar.executar(Loja.VISITANTE, sessao, "chave-1234", para("MG", 2000))).codigo());
        PedidoDTO p = comprar.executar(Loja.VISITANTE, sessao, "chave-1234", para("MG", 3800)).pedido();
        assertEquals(1800, p.freteCentavos());
        assertEquals(3800, p.totalCentavos());
        assertEquals(1, Integer.parseInt(ariel("/_cotacoes")) - antes, "a compra usou a cotação guardada");
    }

    @Test
    void mudarCarrinhoOuDestinoPedeOutraCotacao() {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        assertEquals(1800, fretes.executar(sessao, "MG", carrinhos.ler(sessao)).centavos());
        carrinhos.gravar(sessao, new ItemCarrinho(Loja.CAFE, 5, Loja.PRECO_CAFE));
        assertEquals(9900, fretes.executar(sessao, "MG", carrinhos.ler(sessao)).centavos());
        ariel("/_estado?fora=true");
        Frete reserva = fretes.executar(sessao, "SP", carrinhos.ler(sessao));
        assertEquals(new Frete(2200 + 250 * 3, 6, "Estimativa da loja"), reserva, "sem o Ariel, vale a tabela da loja");
    }

    @Test
    void tabelaDaLojaCobraMaisParaLonge() {
        ITransporte t = new TransportePorTabela();
        Carga leve = new Carga(100, 100, 100);
        assertTrue(t.cotar("GO", leve).centavos() < t.cotar("MG", leve).centavos());
        assertTrue(t.cotar("MG", leve).centavos() < t.cotar("AM", leve).centavos());
        assertEquals(2, new Carga(1001, 1, 1).pesoKg());
    }

    @Test
    void destinoEhExigidoEConferido() {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        assertEquals("FALTA_DESTINO", assertThrows(ErroNegocio.class, () -> comprar.executar(Loja.VISITANTE, sessao, "chave-1234", para(null, 2000))).codigo());
        given().queryParam("uf", "XX").get("/api/v1/frete").then().statusCode(400);
        given().queryParam("uf", "MG").get("/api/v1/frete").then().statusCode(422).body("codigo", equalTo("CARRINHO_VAZIO"));
        given().get("/api/v1/carrinho").then().body("pedeFrete", equalTo(true));
    }

    @Test
    void filaAtendeNaOrdemENoRitmo() {
        filaCom(0);
        List<String> pessoas = List.of(UUID.randomUUID().toString(), UUID.randomUUID().toString(), UUID.randomUUID().toString());
        assertEquals(List.of(1L, 2L, 3L), pessoas.stream().map(p -> fila.executar(p).posicao()).toList());
        assertEquals(3, fila.executar(pessoas.get(2)).posicao(), "perguntar de novo não muda o lugar");
        banco.executar("update fila_ritmo set medido_em = now() - interval '1 second'");
        assertEquals(List.of(true, true, false), pessoas.stream().map(p -> fila.executar(p).liberado()).toList(), "duas pessoas por segundo");
        assertEquals(1, fila.executar(pessoas.get(2)).posicao());
    }

    @Test
    void tempoParadoNaoAcumulaVagas() {
        filaCom(0);
        banco.executar("update fila_ritmo set medido_em = now() - interval '1 hour'");
        fila.executar(UUID.randomUUID().toString());
        long folga = banco.buscar("select liberados - (select last_value from fila_numero) from fila_ritmo", r -> r.getLong(1)).orElseThrow();
        assertEquals(2, folga);
    }

    @Test
    void semAVezNaoCompraEUmaVezValeUmaCompra() {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        filaCom(0);
        ErroNegocio e = assertThrows(ErroNegocio.class, () -> comprar.executar(Loja.VISITANTE, sessao, "chave-1234", para("MG", 3800)));
        assertEquals(MotivoDaRecusa.MUITAS_CHAMADAS, e.motivo());
        assertEquals(0, estoque.conferir(0, 500).get(0).saldo().reservado());
        banco.executar("update fila_ritmo set medido_em = now() - interval '1 second'");
        assertTrue(comprar.executar(Loja.VISITANTE, sessao, "chave-1234", para("MG", 3800)).novo());
        assertFalse(comprar.executar(Loja.VISITANTE, sessao, "chave-1234", para("MG", 3800)).novo(), "repetir a compra não pede outra vez");
        filaCom(0);
        carrinhos.gravar(sessao, new ItemCarrinho(Loja.CAFE, 1, Loja.PRECO_CAFE));
        assertEquals("FILA", assertThrows(ErroNegocio.class, () -> comprar.executar(Loja.VISITANTE, sessao, "chave-5678", para("MG", 3800))).codigo());
    }

    @Test
    void passeVencidoVoltaParaOFim() {
        String sessao = UUID.randomUUID().toString();
        assertTrue(fila.executar(sessao).liberado());
        banco.executar("update fila set passe_ate = now() - interval '1 second' where sessao = ?", sessao);
        banco.executar("update fila_ritmo set liberados = (select last_value from fila_numero)");
        assertFalse(fila.executar(sessao).liberado());
        String cookie = "c".repeat(64);
        Sessao outra = new Sessao();
        outra.definir(cookie);
        carrinhos.gravar(outra.id(), new ItemCarrinho(Loja.CAFE, 1, Loja.PRECO_CAFE));
        given().header("Cookie", PortaDaSessao.COOKIE + "=" + cookie).post("/api/v1/fila").then().statusCode(200).body("liberado", equalTo(false))
                .body("posicao", equalTo(2));
    }

    /** Uma vez vale uma compra, mesmo com doze chamadas simultâneas e chaves diferentes. */
    @Test
    void umPasseNaoValeVariasComprasSimultaneas() throws Exception {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        filaCom(1);
        fretes.executar(sessao, "MG", carrinhos.ler(sessao));
        List<Callable<Boolean>> compras = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            String chave = "chave-%04d".formatted(i);
            compras.add(() -> {
                try {
                    return comprar.executar(Loja.VISITANTE, sessao, chave, para("MG", 3800)).novo();
                } catch (ErroNegocio e) {
                    return false;
                }
            });
        }
        int feitas = 0;
        try (var linhas = Executors.newFixedThreadPool(12)) {
            for (var f : linhas.invokeAll(compras)) {
                feitas += f.get() ? 1 : 0;
            }
        }
        assertEquals(1, feitas);
        Loja.conferir(estoque);
    }

    @Test
    void semCarrinhoNaoEntraNaFila() {
        given().post("/api/v1/fila").then().statusCode(422);
        assertEquals(0, banco.buscar("select count(*) from fila", r -> r.getInt(1)).orElseThrow());
    }
}
