package porcia.catalogo;

import io.quarkus.cache.CacheInvalidateAll;
import io.quarkus.cache.CacheResult;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.time.Duration;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.catalogo.configuracao.ConfiguracaoDasFotos;
import porcia.catalogo.foto.integracao.IArmazemDeFotos;

/** Páginas da loja prontas para enviar, com o endereço das fotos já assinado. */
@ApplicationScoped
class Vitrine {

    static final int POR_PAGINA = 24;

    record Item(long id, String nome, String descricao, int precoCentavos, String foto) {
    }

    record Pagina(List<Item> itens, int pagina, boolean temMais) {
    }

    private final Produtos produtos;
    private final IArmazemDeFotos fotos;
    private final ConfiguracaoDasFotos configuracao;
    private final Duration cache;
    private final Duration cacheNavegador;

    Vitrine(Produtos produtos, IArmazemDeFotos fotos, ConfiguracaoDasFotos configuracao, @ConfigProperty(name = "porcia.vitrine.cache") Duration cache,
            @ConfigProperty(name = "porcia.vitrine.cache-navegador") Duration cacheNavegador) {
        this.produtos = produtos;
        this.fotos = fotos;
        this.configuracao = configuracao;
        this.cache = cache;
        this.cacheNavegador = cacheNavegador;
    }

    void conferirPrazos(@Observes StartupEvent partida) {
        conferirPrazos(cache.plus(cacheNavegador), configuracao.validade());
    }

    /** A página mais velha possível ainda precisa de metade da validade para o navegador buscar as fotos. */
    static void conferirPrazos(Duration idadeMaxima, Duration validadeDaFoto) {
        if (idadeMaxima.multipliedBy(2).compareTo(validadeDaFoto) > 0) {
            throw new IllegalStateException("cache da vitrine (" + idadeMaxima + ") passa da metade da validade da foto (" + validadeDaFoto + ")");
        }
    }

    @CacheResult(cacheName = "vitrine")
    Pagina pagina(String termoNormalizado, int pagina) {
        List<Produto> achados = produtos.ativos(termoNormalizado, pagina * POR_PAGINA, POR_PAGINA);
        return new Pagina(achados.stream().limit(POR_PAGINA).map(this::item).toList(), pagina, achados.size() > POR_PAGINA);
    }

    Item item(Produto p) {
        return new Item(p.id(), p.nome(), p.descricao(), p.precoCentavos(), p.foto() == null ? null : fotos.endereco(p.foto()));
    }

    /** Vale para esta réplica; as outras se atualizam quando o cache vence. */
    @CacheInvalidateAll(cacheName = "vitrine")
    void esquecer() {
        // o interceptador limpa o cache
    }

    long cacheNavegadorSegundos() {
        return cacheNavegador.toSeconds();
    }
}
