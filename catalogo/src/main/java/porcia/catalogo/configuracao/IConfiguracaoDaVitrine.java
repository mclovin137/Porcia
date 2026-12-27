package porcia.catalogo.configuracao;

import io.smallrye.config.ConfigMapping;
import java.time.Duration;

@ConfigMapping(prefix = "porcia.vitrine")
public interface IConfiguracaoDaVitrine {

    Duration cache();

    Duration cacheNavegador();
}
