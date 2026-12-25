package porcia.comum.evento.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.evento.dao.OutboxDAO;

@ApplicationScoped
public class LimparEventosActor {

    private final OutboxDAO outbox;

    LimparEventosActor(OutboxDAO outbox) {
        this.outbox = outbox;
    }

    /** Eventos entregues há mais de sete dias. */
    public int executar() {
        return outbox.apagarAntigos();
    }
}
