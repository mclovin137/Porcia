package porcia.pedidos.evento.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.comum.Banco;

@ApplicationScoped
public class InboxDAO implements IInboxDAO {

    private final Banco banco;

    InboxDAO(Banco banco) {
        this.banco = banco;
    }

    @Override
    public boolean conhece(UUID evento) {
        return banco.buscar("select 1 from inbox where evento_id = ?", r -> true, evento).isPresent();
    }

    @Override
    public boolean registrar(UUID evento, String tipo) {
        return banco.executar("insert into inbox (evento_id, tipo) values (?, ?) on conflict (evento_id) do nothing", evento, tipo) == 1;
    }

    @Override
    public int apagarAntigos() {
        return banco.executar("delete from inbox where tratado_em < now() - interval '30 days'");
    }
}
