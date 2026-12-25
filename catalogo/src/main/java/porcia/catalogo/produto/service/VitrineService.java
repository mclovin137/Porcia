package porcia.catalogo.produto.service;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;

@ApplicationScoped
public class VitrineService {

    public static final int POR_PAGINA = 24;

    /** Uma linha além da página diz se há próxima sem contar a tabela. */
    public int linhasAPedir() {
        return POR_PAGINA + 1;
    }

    public boolean temMais(int linhasAchadas) {
        return linhasAchadas > POR_PAGINA;
    }

    /** A página mais velha possível ainda precisa de metade da validade para o navegador buscar as fotos. */
    public void conferirPrazos(Duration idadeMaxima, Duration validadeDaFoto) {
        if (idadeMaxima.multipliedBy(2).compareTo(validadeDaFoto) > 0) {
            throw new IllegalStateException("cache da vitrine (" + idadeMaxima + ") passa da metade da validade da foto (" + validadeDaFoto + ")");
        }
    }
}
