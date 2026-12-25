package porcia.comum;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.ext.Provider;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Exige o token da administração. Sem token configurado, a administração fica fechada. */
@Provider
@Administracao
public class PortaDaAdministracao implements ContainerRequestFilter {

    private final Segredo segredo;

    PortaDaAdministracao(@ConfigProperty(name = "porcia.admin.token") Optional<String> token) {
        this.segredo = new Segredo(token);
    }

    @Override
    public void filter(ContainerRequestContext pedido) {
        segredo.exigir(pedido.getHeaderString(HttpHeaders.AUTHORIZATION));
    }
}
