package porcia.pedidos.manutencao.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.evento.actor.LimparEventosActor;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.fila.dao.FilaDAO;
import porcia.pedidos.frete.dao.FreteDAO;
import porcia.pedidos.pedido.dao.PedidoDAO;

@ApplicationScoped
public class LimparVencidosActor {

    private final LimparEventosActor limparEventos;
    private final ICarrinhoDAO carrinhos;
    private final FreteDAO fretes;
    private final FilaDAO fila;
    private final PedidoDAO pedidos;
    private final Duration guardarEmail;
    private final Duration periodoDoTeto;

    LimparVencidosActor(LimparEventosActor limparEventos, ICarrinhoDAO carrinhos, FreteDAO fretes, FilaDAO fila,
                        PedidoDAO pedidos, @ConfigProperty(name = "porcia.avisos.guardar-email") Duration guardarEmail,
                        @ConfigProperty(name = "porcia.visitante.periodo") Duration periodoDoTeto) {
        this.limparEventos = limparEventos;
        this.carrinhos = carrinhos;
        this.fretes = fretes;
        this.fila = fila;
        this.pedidos = pedidos;
        this.guardarEmail = guardarEmail;
        this.periodoDoTeto = periodoDoTeto;
    }

    public void executar() {
        limparEventos.executar();
        carrinhos.apagarVencidos();
        fretes.apagarVencidos();
        fila.apagarAntigos();
        pedidos.esquecerEmails(guardarEmail);
        pedidos.esquecerVisitantes(periodoDoTeto);
    }
}
