package porcia.pedidos.evento.rest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import java.util.List;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import porcia.comum.Segredo;
import porcia.comum.evento.dto.EventoDTO;
import porcia.pedidos.evento.actor.TratarEventoActor;

/** Entrada dos eventos do catálogo na loja pública, onde não há fila. O Ingress local não expõe este caminho. */
@Path("/interno/eventos")
class EventoREST {

    private final Segredo segredo;
    private final TratarEventoActor tratar;

    EventoREST(@ConfigProperty(name = "porcia.eventos.token") Optional<String> token, TratarEventoActor tratar) {
        this.segredo = new Segredo(token);
        this.tratar = tratar;
    }

    @POST
    @APIResponse(responseCode = "204", description = "Eventos tratados")
    public void receber(@HeaderParam("Authorization") String autorizacao, @NotNull @Size(max = 10) List<@NotNull EventoDTO> eventos) {
        segredo.exigir(autorizacao);
        eventos.forEach(tratar::executar);
    }
}
