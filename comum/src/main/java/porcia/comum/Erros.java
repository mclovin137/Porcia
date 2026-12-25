package porcia.comum;

import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class Erros {

    @ServerExceptionMapper
    public Response negocio(ErroNegocio e) {
        return Response.status(e.status()).header("Cache-Control", "no-store").type("application/json").entity(e.corpo()).build();
    }
}
