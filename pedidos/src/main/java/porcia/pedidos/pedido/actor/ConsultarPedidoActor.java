package porcia.pedidos.pedido.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.comum.ErroNegocio;
import porcia.pedidos.pedido.builder.PedidoBuilder;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dto.PedidoDTO;

@ApplicationScoped
public class ConsultarPedidoActor {

    private final IPedidoDAO pedidos;
    private final PedidoBuilder builder;

    ConsultarPedidoActor(IPedidoDAO pedidos, PedidoBuilder builder) {
        this.pedidos = pedidos;
        this.builder = builder;
    }

    /** Pedido de outra sessão é tratado como inexistente. */
    public PedidoDTO executar(String sessao, UUID id) {
        return pedidos.buscarDaSessao(id, sessao).map(builder::resposta).orElseThrow(() -> ErroNegocio.naoEncontrado("Pedido"));
    }
}
