package porcia.pedidos.comum.sessao;

import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.Segredo;

/** Na loja pública, só o Worker conhece este segredo. Sem ele, como no ambiente local, qualquer um chama. */
@Startup
@ApplicationScoped
class SegredoDaBorda {

    static final String CABECALHO = "X-Porcia-Borda";

    private final Optional<Segredo> segredo;

    SegredoDaBorda(@ConfigProperty(name = "porcia.borda.segredo") Optional<String> configurado,
            @ConfigProperty(name = "porcia.borda.exigida", defaultValue = "false") boolean exigida) {
        if (exigida && configurado.isEmpty()) {
            throw new IllegalStateException("PORCIA_BORDA_SEGREDO é obrigatório na loja pública");
        }
        this.segredo = configurado.map(s -> new Segredo(Optional.of(s)));
    }

    void exigir(String recebido) {
        segredo.ifPresent(s -> s.exigir(recebido));
    }
}
