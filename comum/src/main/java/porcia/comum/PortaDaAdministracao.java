package porcia.comum;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.ext.Provider;

/** Exige o token da administração. Sem token configurado, a administração fica fechada. */
@Provider
@Administracao
public class PortaDaAdministracao implements ContainerRequestFilter {

    private final ChaveDaAdministracao chave;

    PortaDaAdministracao(ChaveDaAdministracao chave) {
        this.chave = chave;
    }

    @Override
    public void filter(ContainerRequestContext pedido) {
        chave.exigir(pedido.getHeaderString(HttpHeaders.AUTHORIZATION));
    }
}
