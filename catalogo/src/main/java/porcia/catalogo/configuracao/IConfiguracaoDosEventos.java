package porcia.catalogo.configuracao;

import io.smallrye.config.ConfigMapping;
import java.net.URI;
import java.util.Optional;

@ConfigMapping(prefix = "porcia.eventos")
interface IConfiguracaoDosEventos {
    String destino();

    String fila();

    String intervalo();

    Optional<URI> url();

    Optional<String> token();
}
