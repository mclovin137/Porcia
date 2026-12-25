package porcia.pedidos;

import io.smallrye.config.ConfigMapping;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;

@ConfigMapping(prefix = "porcia.frete")
interface ConfiguracaoDoFrete {
    String onde();

    String origem();

    Duration validade();

    Ariel ariel();

    interface Ariel {
        URI url();

        Duration prazo();

        Optional<String> usuario();

        Optional<String> senha();
    }
}
