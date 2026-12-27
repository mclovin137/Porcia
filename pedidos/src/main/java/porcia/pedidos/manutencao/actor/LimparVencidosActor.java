package porcia.pedidos.manutencao.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.evento.actor.LimparEventosActor;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.evento.dao.IInboxDAO;
import porcia.pedidos.fila.dao.IFilaDAO;
import porcia.pedidos.frete.dao.IFreteDAO;
import porcia.pedidos.pedido.dao.IPedidoDAO;

@ApplicationScoped
public class LimparVencidosActor {

    private final LimparEventosActor limparEventos;
    private final IInboxDAO inbox;
    private final ICarrinhoDAO carrinhos;
    private final IFreteDAO fretes;
    private final IFilaDAO fila;
    private final IPedidoDAO pedidos;
    private final Duration guardarEmail;
    private final Duration periodoDoTeto;

    LimparVencidosActor(LimparEventosActor limparEventos, IInboxDAO inbox, ICarrinhoDAO carrinhos, IFreteDAO fretes, IFilaDAO fila,
                        IPedidoDAO pedidos, @ConfigProperty(name = "porcia.avisos.guardar-email") Duration guardarEmail,
                        @ConfigProperty(name = "porcia.visitante.periodo") Duration periodoDoTeto) {
        this.limparEventos = limparEventos;
        this.inbox = inbox;
        this.carrinhos = carrinhos;
        this.fretes = fretes;
        this.fila = fila;
        this.pedidos = pedidos;
        this.guardarEmail = guardarEmail;
        this.periodoDoTeto = periodoDoTeto;
    }

    public void executar() {
        limparEventos.executar();
        inbox.apagarAntigos();
        carrinhos.apagarVencidos();
        fretes.apagarVencidos();
        fila.apagarAntigos();
        pedidos.esquecerEmails(guardarEmail);
        pedidos.esquecerVisitantes(periodoDoTeto);
    }
}
