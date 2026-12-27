package porcia.pedidos.fila.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.OptionalLong;
import porcia.pedidos.configuracao.IConfiguracaoDaFila;
import porcia.pedidos.fila.dao.IFilaDAO;
import porcia.pedidos.fila.dominio.Lugar;

/** Num pico, as compras chegam ao estoque no ritmo que ele aguenta, na ordem de chegada. Perguntar muitas vezes não muda a ordem. */
@ApplicationScoped
public class ConsultarLugarActor {

    private final IFilaDAO fila;
    private final IConfiguracaoDaFila configuracao;

    ConsultarLugarActor(IFilaDAO fila, IConfiguracaoDaFila configuracao) {
        this.fila = fila;
        this.configuracao = configuracao;
    }

    /** Entra na fila, ou informa o lugar de quem já está. */
    public Lugar executar(String sessao) {
        if (!configuracao.ativa()) {
            return Lugar.LIVRE;
        }
        fila.entrar(sessao);
        fila.avancar(configuracao.porSegundo());
        fila.darPasseSeForAVez(sessao, configuracao.passe());
        OptionalLong posicao = fila.posicao(sessao);
        return posicao.isPresent() ? Lugar.esperando(posicao.getAsLong(), configuracao.porSegundo()) : Lugar.LIVRE;
    }
}
