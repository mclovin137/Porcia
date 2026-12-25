package porcia.pedidos.manutencao.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.evento.actor.LimparEventosActor;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.fila.dao.FilaDAO;
import porcia.pedidos.frete.dao.FreteDAO;

@ApplicationScoped
public class LimparVencidosActor {

    private final LimparEventosActor limparEventos;
    private final ICarrinhoDAO carrinhos;
    private final FreteDAO fretes;
    private final FilaDAO fila;

    LimparVencidosActor(LimparEventosActor limparEventos, ICarrinhoDAO carrinhos, FreteDAO fretes, FilaDAO fila) {
        this.limparEventos = limparEventos;
        this.carrinhos = carrinhos;
        this.fretes = fretes;
        this.fila = fila;
    }

    public void executar() {
        limparEventos.executar();
        carrinhos.apagarVencidos();
        fretes.apagarVencidos();
        fila.apagarAntigos();
    }
}
