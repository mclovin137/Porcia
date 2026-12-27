package porcia.pedidos.comum.sessao;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;
import java.util.regex.Pattern;
import porcia.pedidos.pedido.dto.VisitanteDTO;

/** O limite por visitante fica no Worker. Chamar o serviço direto, pelo endereço dele, não pode ser um atalho. */
@Provider
@ComSessao
@Priority(Priorities.AUTHENTICATION)
class PortaDaBorda implements ContainerRequestFilter {

    static final String VISITANTE = "X-Porcia-Visitante";
    static final String VIZINHANCA = "X-Porcia-Vizinhanca";
    /** Quem chega sem marca divide um teto só: esconder a origem não rende mais unidades. */
    private static final VisitanteDTO DESCONHECIDO = new VisitanteDTO("desconhecido", "desconhecido");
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
        String vizinhanca = pedido.getHeaderString(VIZINHANCA);
        sessao.identificar(valida(marca) && valida(vizinhanca) ? new VisitanteDTO(marca, vizinhanca) : DESCONHECIDO);
    }

    private static boolean valida(String marca) {
        return marca != null && FORMATO.matcher(marca).matches();
    }
}
