package porcia.pedidos;

import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import porcia.pedidos.sessao.rest.ComSessao;
import porcia.pedidos.sessao.rest.Sessao;

@Path("/api/fila")
@ComSessao
class FilaApi {

    private final Sessao sessao;
    private final Fila fila;

    FilaApi(Sessao sessao, Fila fila) {
        this.sessao = sessao;
        this.fila = fila;
    }

    @POST
    public Fila.Lugar lugar() {
        return fila.lugar(sessao.id());
    }
}
