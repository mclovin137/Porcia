package porcia.pedidos.fila.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.fila.dominio.Lugar;

@ApplicationScoped
public class ExigirVezActor {

    private final ConsultarLugarActor consultar;

    ExigirVezActor(ConsultarLugarActor consultar) {
        this.consultar = consultar;
    }

    public void executar(String sessao) {
        Lugar l = consultar.executar(sessao);
        if (!l.liberado()) {
            throw new ErroNegocio(MotivoDaRecusa.MUITAS_CHAMADAS, "FILA", "Muita gente comprando agora. Você está na fila.",
                    Map.of("posicao", l.posicao(), "esperaSegundos", l.esperaSegundos()));
        }
    }
}
