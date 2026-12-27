package porcia.pedidos.configuracao;

import io.smallrye.config.ConfigMapping;
import java.time.Duration;

@ConfigMapping(prefix = "porcia.fila")
public interface IConfiguracaoDaFila {

    boolean ativa();

    int porSegundo();

    /** Por quanto tempo a vez fica guardada para quem chegou nela. */
    Duration passe();
}
