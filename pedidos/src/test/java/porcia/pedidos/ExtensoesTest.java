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
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.comum.Nuvem;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.estoque.dao.EstoqueDAO;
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
    EstoqueDAO estoque;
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
        assertEquals("TOTAL_MUDOU", assertThrows(ErroNegocio.class, () -> comprar.executar(sessao, "chave-1234", para("MG", 2000))).codigo());
        PedidoDTO p = comprar.executar(sessao, "chave-1234", para("MG", 3800)).pedido();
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
        assertEquals("FALTA_DESTINO", assertThrows(ErroNegocio.class, () -> comprar.executar(sessao, "chave-1234", para(null, 2000))).codigo());
        given().queryParam("uf", "XX").get("/api/frete").then().statusCode(400);
        given().queryParam("uf", "MG").get("/api/frete").then().statusCode(422).body("codigo", equalTo("CARRINHO_VAZIO"));
        given().get("/api/carrinho").then().body("pedeFrete", equalTo(true));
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
        ErroNegocio e = assertThrows(ErroNegocio.class, () -> comprar.executar(sessao, "chave-1234", para("MG", 3800)));
        assertEquals(MotivoDaRecusa.MUITAS_CHAMADAS, e.motivo());
        assertEquals(0, estoque.conferir().get(0).saldo().reservado());
        banco.executar("update fila_ritmo set medido_em = now() - interval '1 second'");
        assertTrue(comprar.executar(sessao, "chave-1234", para("MG", 3800)).novo());
        assertFalse(comprar.executar(sessao, "chave-1234", para("MG", 3800)).novo(), "repetir a compra não pede outra vez");
        filaCom(0);
        carrinhos.gravar(sessao, new ItemCarrinho(Loja.CAFE, 1, Loja.PRECO_CAFE));
        assertEquals("FILA", assertThrows(ErroNegocio.class, () -> comprar.executar(sessao, "chave-5678", para("MG", 3800))).codigo());
    }

    @Test
    void passeVencidoVoltaParaOFim() {
        String sessao = UUID.randomUUID().toString();
        assertTrue(fila.executar(sessao).liberado());
        banco.executar("update fila set passe_ate = now() - interval '1 second' where sessao = ?", sessao);
        banco.executar("update fila_ritmo set liberados = (select last_value from fila_numero)");
        assertFalse(fila.executar(sessao).liberado());
        given().post("/api/fila").then().statusCode(200).body("liberado", equalTo(false)).body("posicao", equalTo(2));
    }
}
