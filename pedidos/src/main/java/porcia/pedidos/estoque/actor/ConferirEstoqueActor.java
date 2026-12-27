package porcia.pedidos.estoque.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.pedidos.estoque.builder.EstoqueBuilder;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.estoque.dto.ConferenciaDTO;

/** Confere o estoque contra os pedidos. Roda no fim de todo teste de carga. */
@ApplicationScoped
public class ConferirEstoqueActor {

    public static final int POR_PAGINA = 500;

    private final IEstoqueDAO estoque;
    private final EstoqueBuilder builder;

    ConferirEstoqueActor(IEstoqueDAO estoque, EstoqueBuilder builder) {
        this.estoque = estoque;
        this.builder = builder;
    }

    public ConferenciaDTO executar(long depoisDe) {
        return builder.resposta(estoque.contaFecha(), estoque.conferir(depoisDe, POR_PAGINA), POR_PAGINA);
    }
}
