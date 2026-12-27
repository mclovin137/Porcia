package porcia.pedidos;

import java.util.List;
import java.util.UUID;
import porcia.comum.Banco;
import porcia.comum.evento.dto.ProdutoAlterado;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.estoque.dominio.ConferenciaDoEstoque;
import porcia.pedidos.pedido.builder.PedidoBuilder;
import porcia.pedidos.pedido.dominio.DadosDaCompra;
import porcia.pedidos.pedido.dto.CompraDTO;
import porcia.pedidos.pedido.dto.VisitanteDTO;
import porcia.pedidos.produto.actor.AtualizarCopiaActor;

/** Prepara produto, estoque e carrinho sem passar pela rede. */
final class Loja {

    static final VisitanteDTO VISITANTE = new VisitanteDTO("v", "v");
    static final int CAFE = 101;
    static final int MEL = 102;
    static final int PRECO_CAFE = 2000;
    static final int PRECO_MEL = 3500;

    private Loja() {
    }

    static void abrir(Banco banco, AtualizarCopiaActor catalogo, IEstoqueDAO estoque, int cafe, int mel) {
        banco.executar("delete from aviso");
        banco.executar("delete from outbox");
        banco.executar("delete from cobranca");
        banco.executar("delete from pedido_item");
        banco.executar("delete from pedido");
        banco.executar("delete from estoque");
        catalogo.executar(new ProdutoAlterado(CAFE, System.nanoTime(), "Café", PRECO_CAFE, 500, 700, true));
        catalogo.executar(new ProdutoAlterado(MEL, System.nanoTime(), "Mel", PRECO_MEL, 500, 700, true));
        estoque.definirInicial(CAFE, cafe);
        estoque.definirInicial(MEL, mel);
    }

    /** Devolve a sessão com um carrinho de um produto. */
    static String sessaoCom(ICarrinhoDAO carrinhos, long produto, int quantidade, int preco) {
        String sessao = UUID.randomUUID().toString();
        carrinhos.gravar(sessao, new ItemCarrinho(produto, quantidade, preco));
        return sessao;
    }

    static CompraDTO compra(long total) {
        return new CompraDTO("ana@exemplo.test", total, null, null);
    }

    static DadosDaCompra dados(CompraDTO compra) {
        return new PedidoBuilder().dados(compra, true);
    }

    static void conferir(IEstoqueDAO estoque) {
        List<ConferenciaDoEstoque> erradas = estoque.conferir(0, 500).stream().filter(c -> !c.certo()).toList();
        if (!erradas.isEmpty()) {
            throw new AssertionError("a conta do estoque não fecha: " + erradas);
        }
    }
}
