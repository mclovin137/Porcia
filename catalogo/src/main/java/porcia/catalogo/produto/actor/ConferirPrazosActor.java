package porcia.catalogo.produto.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.catalogo.configuracao.IConfiguracaoDaVitrine;
import porcia.catalogo.configuracao.IConfiguracaoDasFotos;
import porcia.catalogo.produto.service.VitrineService;

@ApplicationScoped
public class ConferirPrazosActor {

    private final VitrineService vitrine;
    private final IConfiguracaoDaVitrine cache;
    private final IConfiguracaoDasFotos fotos;

    ConferirPrazosActor(VitrineService vitrine, IConfiguracaoDaVitrine cache, IConfiguracaoDasFotos fotos) {
        this.vitrine = vitrine;
        this.cache = cache;
        this.fotos = fotos;
    }

    public void executar() {
        vitrine.conferirPrazos(cache.cache().plus(cache.cacheNavegador()), fotos.validade());
    }
}
