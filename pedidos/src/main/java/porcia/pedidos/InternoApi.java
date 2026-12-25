package porcia.pedidos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import java.util.List;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.Segredo;
import porcia.comum.evento.dto.Evento;

/** Entrada dos eventos do catálogo na loja pública, onde não há fila. O Ingress local não expõe este caminho. */
@Path("/interno/eventos")
class InternoApi {

    private final Segredo segredo;
    private final Tratador tratador;

    InternoApi(@ConfigProperty(name = "porcia.eventos.token") Optional<String> token, Tratador tratador) {
        this.segredo = new Segredo(token);
        this.tratador = tratador;
    }

    @POST
    public void receber(@HeaderParam("Authorization") String autorizacao, @NotNull @Size(max = 10) List<@NotNull Evento> eventos) {
        segredo.exigir(autorizacao);
        eventos.forEach(tratador::tratar);
    }
}
