package porcia.pedidos.pedido.actor;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.fila.actor.UsarVezActor;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.NovoPedido;
import porcia.pedidos.pedido.dominio.Pedido;

/** Pedido, itens e baixa do estoque numa transação só: se um produto esgotou, nada fica reservado. */
@ApplicationScoped
public class GravarReservaActor {

    private final IPedidoDAO pedidos;
    private final IEstoqueDAO estoque;
    private final UsarVezActor usarVez;
    private final ConferirTetoActor conferirTeto;

    GravarReservaActor(IPedidoDAO pedidos, IEstoqueDAO estoque, UsarVezActor usarVez, ConferirTetoActor conferirTeto) {
        this.pedidos = pedidos;
        this.estoque = estoque;
        this.usarVez = usarVez;
        this.conferirTeto = conferirTeto;
    }

    /** Falso se outra chamada com a mesma chave gravou antes. */
    public boolean executar(NovoPedido novo) {
        return QuarkusTransaction.requiringNew().call(() -> gravar(novo));
    }

    private boolean gravar(NovoPedido novo) {
        if (!pedidos.criar(novo)) {
            return false;
        }
        conferirTeto.executar(novo);
        usarVez.executar(novo.sessao());
        for (Pedido.Item item : novo.itens()) {
            if (!estoque.reservar(item.produtoId(), item.quantidade())) {
                throw new ErroNegocio(MotivoDaRecusa.CONFLITO, "ESGOTADO", item.nome() + " esgotou", Map.of("produtoId", item.produtoId()));
            }
            pedidos.incluir(novo.id(), item);
        }
        return true;
    }
}
