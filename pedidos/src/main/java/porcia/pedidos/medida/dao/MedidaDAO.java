package porcia.pedidos.medida.dao;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.Banco;

@ApplicationScoped
public class MedidaDAO implements IMedidaDAO {

    private final Banco banco;

    MedidaDAO(Banco banco) {
        this.banco = banco;
    }

    @Override
    public long pedidosEmAberto() {
        return banco.buscar("select count(*) from pedido where estado in ('RESERVADO', 'EM_ANALISE')", r -> r.getLong(1)).orElseThrow();
    }

    @Override
    public long eventosPendentes() {
        return banco.buscar("select count(*) from outbox where enviado_em is null", r -> r.getLong(1)).orElseThrow();
    }
}
