package porcia.pedidos.estoque.actor;

import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.estoque.dominio.FaixaDoEstoque;

@ApplicationScoped
public class ConsultarDisponibilidadeActor {

    private final IEstoqueDAO estoque;

    ConsultarDisponibilidadeActor(IEstoqueDAO estoque) {
        this.estoque = estoque;
    }

    /** Um segundo de cache: a página consulta muito e a palavra final é sempre a da reserva. */
    @CacheResult(cacheName = "disponibilidade")
    public Map<Long, String> executar(List<Long> produtosEmOrdem) {
        return estoque.disponiveis(produtosEmOrdem).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> FaixaDoEstoque.de(e.getValue()).name()));
    }
}
