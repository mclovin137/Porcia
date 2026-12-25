package porcia.comum;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Separada do filtro porque ele nasce durante a compilação nativa, quando o token ainda não existe. */
@ApplicationScoped
class ChaveDaAdministracao {

    private final Segredo segredo;

    ChaveDaAdministracao(@ConfigProperty(name = "porcia.admin.token") Optional<String> token) {
        this.segredo = new Segredo(token);
    }

    void exigir(String autorizacao) {
        segredo.exigir(autorizacao);
    }
}
