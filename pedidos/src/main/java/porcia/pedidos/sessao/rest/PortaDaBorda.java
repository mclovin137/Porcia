package porcia.pedidos.sessao.rest;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;
import java.util.regex.Pattern;

/** O limite por visitante fica no Worker. Chamar o serviço direto, pelo endereço dele, não pode ser um atalho. */
@Provider
@ComSessao
@Priority(Priorities.AUTHENTICATION)
class PortaDaBorda implements ContainerRequestFilter {

    static final String VISITANTE = "X-Porcia-Visitante";
    /** Quem chega sem marca divide um teto só: esconder a origem não rende mais unidades. */
    static final String DESCONHECIDO = "desconhecido";
    private static final Pattern FORMATO = Pattern.compile("[0-9a-f]{64}");

    private final SegredoDaBorda segredo;
    private final Sessao sessao;

    PortaDaBorda(SegredoDaBorda segredo, Sessao sessao) {
        this.segredo = segredo;
        this.sessao = sessao;
    }

    @Override
    public void filter(ContainerRequestContext pedido) {
        segredo.exigir(pedido.getHeaderString(SegredoDaBorda.CABECALHO));
        String marca = pedido.getHeaderString(VISITANTE);
        sessao.identificar(marca != null && FORMATO.matcher(marca).matches() ? marca : DESCONHECIDO);
    }
}
