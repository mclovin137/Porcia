package porcia.catalogo.produto.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.catalogo.configuracao.ConfiguracaoDaVitrine;
import porcia.catalogo.configuracao.ConfiguracaoDasFotos;
import porcia.catalogo.produto.service.VitrineService;

@ApplicationScoped
public class ConferirPrazosActor {

    private final VitrineService vitrine;
    private final ConfiguracaoDaVitrine cache;
    private final ConfiguracaoDasFotos fotos;

    ConferirPrazosActor(VitrineService vitrine, ConfiguracaoDaVitrine cache, ConfiguracaoDasFotos fotos) {
        this.vitrine = vitrine;
        this.cache = cache;
        this.fotos = fotos;
    }

    public void executar() {
        vitrine.conferirPrazos(cache.cache().plus(cache.cacheNavegador()), fotos.validade());
    }
}
