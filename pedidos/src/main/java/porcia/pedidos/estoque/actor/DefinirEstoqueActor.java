package porcia.pedidos.estoque.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.estoque.builder.EstoqueBuilder;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.estoque.dto.SaldoDoEstoqueDTO;

/** Define o total que já entrou na loja. */
@ApplicationScoped
public class DefinirEstoqueActor {

    private final IEstoqueDAO estoque;
    private final EstoqueBuilder builder;

    DefinirEstoqueActor(IEstoqueDAO estoque, EstoqueBuilder builder) {
        this.estoque = estoque;
        this.builder = builder;
    }

    public SaldoDoEstoqueDTO executar(long produto, int inicial) {
        return estoque.definirInicial(produto, inicial).map(builder::resposta)
                .orElseThrow(() -> new ErroNegocio(MotivoDaRecusa.CONFLITO, "ESTOQUE_JA_SAIU", "Já foram reservadas ou vendidas mais unidades do que isso"));
    }
}
