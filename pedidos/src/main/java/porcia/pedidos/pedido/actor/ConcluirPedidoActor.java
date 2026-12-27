package porcia.pedidos.pedido.actor;

import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.comum.evento.builder.EventoBuilder;
import porcia.comum.evento.dao.IOutboxDAO;
import porcia.comum.evento.dto.PedidoConfirmado;
import porcia.comum.registro.dao.IRegistroDAO;
import porcia.comum.registro.dominio.Autor;
import porcia.comum.registro.dominio.Registro;
import porcia.pagamento.cobranca.dominio.Situacao;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.pedido.dao.IPedidoDAO;
import porcia.pedidos.pedido.dominio.EstadoDoPedido;
import porcia.pedidos.pedido.service.PedidoService;

/** Leva o pedido a um estado final. A resposta do pagamento já chegou: nenhuma chamada externa acontece aqui. */
@ApplicationScoped
public class ConcluirPedidoActor {

    private final IPedidoDAO pedidos;
    private final IEstoqueDAO estoque;
    private final IOutboxDAO outbox;
    private final IRegistroDAO registros;
    private final EventoBuilder eventos;
    private final PedidoService service;
    private final MeterRegistry metricas;

    ConcluirPedidoActor(IPedidoDAO pedidos, IEstoqueDAO estoque, IOutboxDAO outbox, IRegistroDAO registros, EventoBuilder eventos,
                        PedidoService service, MeterRegistry metricas) {
        this.pedidos = pedidos;
        this.estoque = estoque;
        this.outbox = outbox;
        this.registros = registros;
        this.eventos = eventos;
        this.service = service;
        this.metricas = metricas;
    }

    public void executar(UUID id, Situacao situacao) {
        EstadoDoPedido para = service.estadoFinal(situacao);
        if (QuarkusTransaction.requiringNew().call(() -> mudar(id, para))) {
            metricas.counter("porcia_pedidos", "estado", para.name()).increment();
        }
    }

    /** Estado, estoque e evento mudam juntos ou não mudam. */
    private boolean mudar(UUID id, EstadoDoPedido para) {
        if (!pedidos.mudar(id, para, EstadoDoPedido.RESERVADO, EstadoDoPedido.EM_ANALISE)) {
            return false;
        }
        if (para == EstadoDoPedido.CONFIRMADO) {
            estoque.vender(id);
            outbox.gravar(eventos.montar(new PedidoConfirmado(id)));
        } else {
            estoque.devolver(id);
        }
        registros.incluir(new Registro(Autor.PAGAMENTO, "PEDIDO_MUDOU", "pedido " + id, para.name(), id));
        return true;
    }
}
