package porcia.comum.registro.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.registro.dao.IRegistroDAO;

@ApplicationScoped
public class LimparRegistrosActor {

    private final IRegistroDAO registros;

    LimparRegistrosActor(IRegistroDAO registros) {
        this.registros = registros;
    }

    public int executar() {
        return registros.apagarAntigos();
    }
}
