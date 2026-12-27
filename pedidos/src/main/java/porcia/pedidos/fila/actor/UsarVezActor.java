package porcia.pedidos.fila.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.configuracao.ConfiguracaoDaFila;
import porcia.pedidos.fila.dao.IFilaDAO;

/** Uma vez vale uma compra. Chamar na transação que reserva: se a reserva não sair, a vez volta. */
@ApplicationScoped
public class UsarVezActor {

    private final IFilaDAO fila;
    private final ConfiguracaoDaFila configuracao;

    UsarVezActor(IFilaDAO fila, ConfiguracaoDaFila configuracao) {
        this.fila = fila;
        this.configuracao = configuracao;
    }

    public void executar(String sessao) {
        if (configuracao.ativa() && !fila.gastarPasse(sessao)) {
            throw new ErroNegocio(MotivoDaRecusa.MUITAS_CHAMADAS, "FILA", "Sua vez já foi usada em outra compra. Você está na fila.");
        }
    }
}
