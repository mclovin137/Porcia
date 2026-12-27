package porcia.pedidos.pedido.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.fila.actor.ExigirVezActor;
import porcia.pedidos.frete.actor.CotarFreteActor;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.DadosDaCompra;
import porcia.pedidos.pedido.dominio.NovoPedido;
import porcia.pedidos.pedido.dominio.Pedido;
import porcia.pedidos.pedido.dominio.Visitante;
import porcia.pedidos.pedido.service.PedidoService;
import porcia.pedidos.produto.dao.IProdutoCopiaDAO;

/** Transforma o carrinho em pedido, uma vez por chave de idempotência. Aqui o estoque é reservado e nada é cobrado. */
@ApplicationScoped
public class ReservarPedidoActor {

    /** {@code novo} é falso quando a chave já tinha um pedido. */
    public record Reserva(Pedido pedido, boolean novo) {
    }

    private final ICarrinhoDAO carrinhos;
    private final IProdutoCopiaDAO produtos;
    private final IPedidoDAO pedidos;
    private final PedidoService service;
    private final ExigirVezActor exigirVez;
    private final CotarFreteActor cotarFrete;
    private final GravarReservaActor gravar;
    private final Duration validade;

    ReservarPedidoActor(ICarrinhoDAO carrinhos, IProdutoCopiaDAO produtos, IPedidoDAO pedidos, PedidoService service, ExigirVezActor exigirVez,
                        CotarFreteActor cotarFrete, GravarReservaActor gravar, @ConfigProperty(name = "porcia.reserva.validade") Duration validade) {
        this.carrinhos = carrinhos;
        this.produtos = produtos;
        this.pedidos = pedidos;
        this.service = service;
        this.exigirVez = exigirVez;
        this.cotarFrete = cotarFrete;
        this.gravar = gravar;
        this.validade = validade;
    }

    public Reserva executar(Visitante visitante, String sessao, String chave, DadosDaCompra compra) {
        String resumo = service.resumir(compra);
        Optional<Reserva> repetida = repetida(sessao, chave, resumo);
        if (repetida.isPresent()) {
            return repetida.get();
        }
        List<ItemCarrinho> carrinho = carrinhos.ler(sessao);
        if (carrinho.isEmpty()) {
            // A chamada gêmea pode ter terminado e esvaziado o carrinho entre as duas leituras acima.
            return repetida(sessao, chave, resumo)
                    .orElseThrow(() -> new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "CARRINHO_VAZIO", "O carrinho está vazio ou venceu"));
        }
        exigirVez.executar(sessao);
        List<Pedido.Item> itens = service.comPrecoAtual(carrinho, produtos.buscar(carrinho.stream().map(ItemCarrinho::produtoId).toList()));
        long frete = cotarFrete.executar(sessao, compra.uf(), carrinho).centavos();
        long total = service.total(itens, frete);
        service.conferirTotal(total, compra.totalCentavos());
        boolean criado = gravar.executar(new NovoPedido(UUID.randomUUID(), visitante, sessao, chave, resumo, compra, itens, frete, total,
                OffsetDateTime.now().plus(validade)));
        return new Reserva(gravado(sessao, chave, resumo).orElseThrow(), criado);
    }

    private Optional<Reserva> repetida(String sessao, String chave, String resumo) {
        return gravado(sessao, chave, resumo).map(p -> new Reserva(p, false));
    }

    private Optional<Pedido> gravado(String sessao, String chave, String resumo) {
        return pedidos.buscarPorChave(sessao, chave).map(g -> service.conferirResumo(g, resumo));
    }
}
