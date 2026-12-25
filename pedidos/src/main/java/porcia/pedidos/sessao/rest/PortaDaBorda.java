package porcia.pedidos.sessao.rest;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;

/** O limite por visitante fica no Worker. Chamar o serviço direto, pelo endereço dele, não pode ser um atalho. */
@Provider
@ComSessao
@Priority(Priorities.AUTHENTICATION)
class PortaDaBorda implements ContainerRequestFilter {

    private final SegredoDaBorda segredo;

    PortaDaBorda(SegredoDaBorda segredo) {
        this.segredo = segredo;
    }

    @Override
    public void filter(ContainerRequestContext pedido) {
        segredo.exigir(pedido.getHeaderString(SegredoDaBorda.CABECALHO));
    }
}
