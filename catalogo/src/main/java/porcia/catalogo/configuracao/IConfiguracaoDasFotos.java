package porcia.catalogo.configuracao;

import io.smallrye.config.ConfigMapping;
import java.net.URI;
import java.time.Duration;

@ConfigMapping(prefix = "porcia.fotos")
public interface IConfiguracaoDasFotos {
    String origem();

    String balde();

    URI enderecoPublico();

    Duration validade();

    String prefixoEstatico();
}
