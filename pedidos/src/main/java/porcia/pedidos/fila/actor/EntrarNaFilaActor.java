package porcia.pedidos.fila.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.pedidos.fila.dominio.Lugar;
import porcia.pedidos.fila.dto.LugarDTO;

@ApplicationScoped
public class EntrarNaFilaActor {

    private final ConsultarLugarActor consultar;

    EntrarNaFilaActor(ConsultarLugarActor consultar) {
        this.consultar = consultar;
    }

    public LugarDTO executar(String sessao) {
        Lugar l = consultar.executar(sessao);
        return new LugarDTO(l.liberado(), l.posicao(), l.esperaSegundos());
    }
}
