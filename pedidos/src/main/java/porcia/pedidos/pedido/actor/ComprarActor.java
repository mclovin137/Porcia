package porcia.pedidos.pedido.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import org.jboss.logging.Logger;
import porcia.pedidos.Caixa;
import porcia.pedidos.Compra;
import porcia.pedidos.Pedido;
import porcia.pedidos.Pedidos;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.fila.actor.UsarVezActor;

/** Primeiro reserva o estoque, depois cobra. */
@ApplicationScoped
public class ComprarActor {

    private static final Logger REGISTRO = Logger.getLogger(ComprarActor.class);

    private final ReservarPedidoActor reservar;
    private final UsarVezActor usarVez;
    private final ICarrinhoDAO carrinhos;
    private final Pedidos pedidos;
    private final Caixa caixa;

    ComprarActor(ReservarPedidoActor reservar, UsarVezActor usarVez, ICarrinhoDAO carrinhos, Pedidos pedidos, Caixa caixa) {
        this.reservar = reservar;
        this.usarVez = usarVez;
        this.carrinhos = carrinhos;
        this.pedidos = pedidos;
        this.caixa = caixa;
    }

    public ReservarPedidoActor.Resultado executar(String sessao, String chave, Compra compra) {
        ReservarPedidoActor.Resultado r = reservar.executar(sessao, chave, compra);
        if (!r.novo()) {
            return r;
        }
        usarVez.executar(sessao);
        esvaziar(sessao, r.pedido().itens());
        caixa.cobrar(new Pedidos.EmAberto(r.pedido().id(), r.pedido().totalCentavos(), compra.cenario(), false));
        return new ReservarPedidoActor.Resultado(pedidos.daSessao(r.pedido().id(), sessao).orElseThrow(), true);
    }

    /** O pedido já existe: se a limpeza falhar, sobra só um carrinho cheio, que não vale repetir a compra. */
    private void esvaziar(String sessao, List<Pedido.Item> itens) {
        try {
            carrinhos.remover(sessao, itens.stream().map(Pedido.Item::produtoId).toList());
        } catch (RuntimeException e) {
            REGISTRO.warnf("carrinho não esvaziado: %s", e.getMessage());
        }
    }
}
