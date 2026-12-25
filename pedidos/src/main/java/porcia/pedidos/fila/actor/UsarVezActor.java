package porcia.pedidos.fila.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.pedidos.configuracao.ConfiguracaoDaFila;
import porcia.pedidos.fila.dao.FilaDAO;

/** Uma vez vale uma compra. */
@ApplicationScoped
public class UsarVezActor {

    private final FilaDAO fila;
    private final ConfiguracaoDaFila configuracao;

    UsarVezActor(FilaDAO fila, ConfiguracaoDaFila configuracao) {
        this.fila = fila;
        this.configuracao = configuracao;
    }

    public void executar(String sessao) {
        if (configuracao.ativa()) {
            fila.sair(sessao);
        }
    }
}
