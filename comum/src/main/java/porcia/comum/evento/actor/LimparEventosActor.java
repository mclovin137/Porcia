package porcia.comum.evento.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.evento.dao.IOutboxDAO;

@ApplicationScoped
public class LimparEventosActor {

    private final IOutboxDAO outbox;

    LimparEventosActor(IOutboxDAO outbox) {
        this.outbox = outbox;
    }

    /** Eventos entregues há mais de sete dias. */
    public int executar() {
        return outbox.apagarAntigos();
    }
}
