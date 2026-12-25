package porcia.pedidos.sessao.rest;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.Segredo;

/** Na loja pública, só o Worker conhece este segredo. Sem ele configurado, como no ambiente local, qualquer um chama. */
@ApplicationScoped
class SegredoDaBorda {

    static final String CABECALHO = "X-Porcia-Borda";

    private final Optional<Segredo> segredo;

    SegredoDaBorda(@ConfigProperty(name = "porcia.borda.segredo") Optional<String> configurado) {
        this.segredo = configurado.map(s -> new Segredo(Optional.of(s)));
    }

    void exigir(String recebido) {
        segredo.ifPresent(s -> s.exigir(recebido));
    }
}
