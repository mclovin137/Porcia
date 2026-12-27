package porcia.pedidos.estoque.actor;

import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.estoque.dominio.FaixaDoEstoque;
import porcia.pedidos.estoque.dto.DisponibilidadeDTO;

@ApplicationScoped
public class ConsultarDisponibilidadeActor {

    private final IEstoqueDAO estoque;

    ConsultarDisponibilidadeActor(IEstoqueDAO estoque) {
        this.estoque = estoque;
    }

    /**
     * Cache {@code disponibilidade}: a chave é a lista de ids em ordem e ele vence em um segundo. Nada o esvazia antes, porque a página consulta muito
     * e a palavra final é sempre a da reserva, que lê o banco.
     */
    @CacheResult(cacheName = "disponibilidade")
    public DisponibilidadeDTO executar(List<Long> produtosEmOrdem) {
        return new DisponibilidadeDTO(estoque.disponiveis(produtosEmOrdem).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> FaixaDoEstoque.de(e.getValue()).name())));
    }
}
