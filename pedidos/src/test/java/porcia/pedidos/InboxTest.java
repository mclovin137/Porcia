package porcia.pedidos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.mailer.MockMailbox;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import porcia.comum.Banco;
import porcia.comum.Nuvem;
import porcia.comum.evento.builder.EventoBuilder;
import porcia.comum.evento.dto.EventoDTO;
import porcia.comum.evento.dto.PedidoConfirmado;
import porcia.comum.evento.dto.ProdutoAlterado;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.evento.actor.TratarEventoActor;
import porcia.pedidos.evento.dao.IInboxDAO;
import porcia.pedidos.pedido.actor.ComprarActor;
import porcia.pedidos.produto.actor.AtualizarCopiaActor;

/** O mesmo evento chegando de novo: a inbox impede o segundo efeito, e só guarda o que de fato foi feito. */
@QuarkusTest
@QuarkusTestResource(value = Nuvem.class, initArgs = @ResourceArg(name = "servico", value = "pedidos"))
class InboxTest {

    private static final long GRANOLA = 900;

    @Inject
    Banco banco;
    @Inject
    EventoBuilder eventos;
    @Inject
    TratarEventoActor tratar;
    @Inject
    IInboxDAO inbox;
    @Inject
    AtualizarCopiaActor catalogo;
    @Inject
    IEstoqueDAO estoque;
    @Inject
    ICarrinhoDAO carrinhos;
    @Inject
    ComprarActor comprar;
    @Inject
    MockMailbox caixaPostal;

    @BeforeEach
    void abrir() {
        Loja.abrir(banco, catalogo, estoque, 10, 10);
        banco.executar("delete from inbox");
        banco.executar("delete from produto where id = ?", GRANOLA);
        caixaPostal.clear();
    }

    private EventoDTO granola(int preco) {
        return eventos.montar(new ProdutoAlterado(GRANOLA, 1, "Granola", preco, 500, 900, true));
    }

    private int registrados() {
        return banco.buscar("select count(*) from inbox", r -> r.getInt(1)).orElseThrow();
    }

    /** A versão é zerada para provar que quem barra a repetição é a inbox, e não a comparação de versões. */
    @Test
    void produtoRepetidoNaoEhAplicadoDeNovo() {
        EventoDTO evento = granola(900);
        tratar.executar(evento);
        banco.executar("update produto set versao = 0, nome = 'intocado' where id = ?", GRANOLA);
        tratar.executar(evento);
        assertEquals("intocado", banco.buscar("select nome from produto where id = ?", r -> r.getString(1), GRANOLA).orElseThrow());
        assertEquals(1, registrados());
    }

    @Test
    void efeitoQueFalhaNaoFicaRegistrado() {
        EventoDTO semPreco = granola(0);
        assertThrows(RuntimeException.class, () -> tratar.executar(semPreco));
        assertFalse(inbox.conhece(semPreco.id()), "a próxima entrega precisa tentar de novo");
    }

    @Test
    void entregasSimultaneasTemUmEfeitoSo() throws Exception {
        EventoDTO evento = granola(900);
        Callable<Boolean> entrega = () -> {
            tratar.executar(evento);
            return true;
        };
        try (var linhas = Executors.newFixedThreadPool(8)) {
            for (var f : linhas.invokeAll(Collections.nCopies(8, entrega))) {
                assertTrue(f.get());
            }
        }
        assertEquals(1, registrados());
    }

    @Test
    void avisoSoEntraNaInboxDepoisDeEnviado() {
        UUID pedido = comprar.executar(Loja.VISITANTE, Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE), "chave-1234",
                Loja.compra(Loja.PRECO_CAFE)).pedido().id();
        EventoDTO evento = eventos.montar(new PedidoConfirmado(pedido));
        banco.executar("insert into aviso (pedido_id, posse_ate) values (?, now() + interval '1 minute')", pedido);
        assertThrows(IllegalStateException.class, () -> tratar.executar(evento));
        assertFalse(inbox.conhece(evento.id()));
        banco.executar("update aviso set posse_ate = now() - interval '1 second'");
        for (EventoDTO entrega : List.of(evento, evento, eventos.montar(new PedidoConfirmado(pedido)))) {
            tratar.executar(entrega);
        }
        assertEquals(1, caixaPostal.getTotalMessagesSent(), "nem outro evento do mesmo pedido repete o e-mail");
        assertEquals(2, registrados());
        Loja.conferir(estoque);
    }

    @Test
    void limpezaTiraSoOQueEhAntigo() {
        EventoDTO antigo = granola(900);
        tratar.executar(antigo);
        banco.executar("update inbox set tratado_em = now() - interval '31 days'");
        EventoDTO novo = granola(900);
        tratar.executar(novo);
        assertEquals(1, inbox.apagarAntigos());
        assertTrue(inbox.conhece(novo.id()));
        assertFalse(inbox.conhece(antigo.id()));
    }
}
