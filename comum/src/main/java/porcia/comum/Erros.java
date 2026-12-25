package porcia.comum;

import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/** Único lugar que liga uma recusa a um status HTTP. */
public class Erros {

    @ServerExceptionMapper
    public Response negocio(ErroNegocio e) {
        return Response.status(status(e.motivo())).header("Cache-Control", "no-store").type("application/json")
                .entity(new ErroDTO(e.codigo(), e.getMessage(), e.detalhe())).build();
    }

    private static int status(MotivoDaRecusa motivo) {
        return switch (motivo) {
            case NAO_AUTORIZADO -> 401;
            case NAO_ENCONTRADO -> 404;
            case CONFLITO -> 409;
            case GRANDE_DEMAIS -> 413;
            case FORMATO_NAO_ACEITO -> 415;
            case SEM_SENTIDO -> 422;
            case MUITAS_CHAMADAS -> 429;
        };
    }
}
