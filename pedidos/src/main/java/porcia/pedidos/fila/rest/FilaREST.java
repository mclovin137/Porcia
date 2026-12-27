package porcia.pedidos.fila.rest;

import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import porcia.pedidos.fila.actor.EntrarNaFilaActor;
import porcia.pedidos.fila.dto.LugarDTO;
import porcia.pedidos.comum.sessao.ComSessao;
import porcia.pedidos.comum.sessao.Sessao;

@Path("/api/v1/fila")
@ComSessao
class FilaREST {

    private final Sessao sessao;
    private final EntrarNaFilaActor entrar;

    FilaREST(Sessao sessao, EntrarNaFilaActor entrar) {
        this.sessao = sessao;
        this.entrar = entrar;
    }

    @POST
    public LugarDTO entrar() {
        return entrar.executar(sessao.id());
    }
}
