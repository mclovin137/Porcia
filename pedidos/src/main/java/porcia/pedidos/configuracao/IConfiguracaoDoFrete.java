package porcia.pedidos.configuracao;

import io.smallrye.config.ConfigMapping;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;

@ConfigMapping(prefix = "porcia.frete")
public interface IConfiguracaoDoFrete {
    String onde();

    String origem();

    Duration validade();

    IAriel ariel();

    interface IAriel {
        URI url();

        /** Onde começa a API do Ariel, com a versão. */
        String caminho();

        Duration prazo();

        Optional<String> usuario();

        Optional<String> senha();
    }
}
