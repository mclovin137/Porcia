package porcia.pedidos;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import porcia.comum.Banco;
import porcia.comum.Nuvem;
import porcia.comum.registro.dao.IRegistroDAO;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.pedido.actor.ComprarActor;
import porcia.pedidos.pedido.actor.ConciliarPedidosActor;
import porcia.pedidos.pedido.dto.CompraDTO;
import porcia.pedidos.produto.actor.AtualizarCopiaActor;

/** O caminho de cada pedido fica escrito, na mesma transação da mudança e sem dado de quem comprou. */
@QuarkusTest
@QuarkusTestResource(value = Nuvem.class, initArgs = @ResourceArg(name = "servico", value = "pedidos"))
class RegistroTest {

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
    ConciliarPedidosActor conciliar;
    @Inject
    IRegistroDAO registros;

    @BeforeEach
    void abrir() {
        banco.executar("delete from registro");
        Loja.abrir(banco, catalogo, estoque, 1, 10);
    }

    private UUID comprarCafe(Cenario cenario) {
        String sessao = Loja.sessaoCom(carrinhos, Loja.CAFE, 1, Loja.PRECO_CAFE);
        return comprar.executar(Loja.VISITANTE, sessao, "chave-1234", new CompraDTO("ana@exemplo.test", Loja.PRECO_CAFE, cenario, null)).pedido().id();
    }

    private List<String> caminho(UUID pedido) {
        return banco.listar("select quem || ' ' || resultado from registro where correlacao = ? order by id", r -> r.getString(1), pedido);
    }

    private int total() {
        return banco.buscar("select count(*) from registro", r -> r.getInt(1)).orElseThrow();
    }

    @Test
    void compraDemoradaDeixaOsTresPassos() {
        UUID pedido = comprarCafe(Cenario.DEMORAR);
        banco.executar("update pedido set proxima_consulta = now()");
        conciliar.executar();
        assertEquals(List.of("CLIENTE RESERVADO", "PAGAMENTO EM_ANALISE", "PAGAMENTO CONFIRMADO"), caminho(pedido));
        String tudo = String.join("\n", banco.listar("select registro::text from registro", r -> r.getString(1)));
        assertFalse(tudo.contains("ana@"), "nenhum dado pessoal no registro");
        Loja.conferir(estoque);
    }

    @Test
    void compraQueNaoAconteceNaoDeixaRegistro() {
        comprarCafe(null);
        int antes = total();
        assertThrows(RuntimeException.class, () -> comprarCafe(null), "o café esgotou");
        assertEquals(antes, total());
    }

    @Test
    void estoqueDefinidoFicaRegistradoEARecusaNao() {
        for (int inicial : new int[] {7, -1}) {
            given().header("Authorization", "Bearer token-de-teste-da-administracao").contentType("application/json").body(Map.of("inicial", inicial))
                    .put("/api/v1/admin/estoque/" + Loja.MEL);
        }
        assertEquals(List.of("ADMINISTRACAO ESTOQUE_DEFINIDO produto 102 inicial 7"),
                banco.listar("select concat_ws(' ', quem, acao, alvo, resultado) from registro", r -> r.getString(1)));
    }

    @Test
    void registroNaoPodeSerAlteradoESaiDepoisDeUmAno() {
        comprarCafe(null);
        assertThrows(RuntimeException.class, () -> banco.executar("update registro set resultado = 'outro'"));
        assertEquals(0, registros.apagarAntigos());
        banco.executar("insert into registro (quando, quem, acao, alvo, resultado, correlacao) "
                + "values (now() - interval '366 days', 'CLIENTE', 'A', 'B', 'C', ?)", UUID.randomUUID());
        assertEquals(1, registros.apagarAntigos());
    }
}
