package porcia.pedidos.comum.sessao;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import porcia.comum.ErroNegocio;

class SegredoDaBordaTest {

    private static final String SEGREDO = "segredo-da-borda-com-mais-de-24";

    @Test
    void semConfigurarTodosPassam() {
        assertDoesNotThrow(() -> new SegredoDaBorda(Optional.empty(), false).exigir(null));
    }

    @Test
    void configuradoSoPassaQuemConhece() {
        SegredoDaBorda borda = new SegredoDaBorda(Optional.of(SEGREDO), true);
        assertDoesNotThrow(() -> borda.exigir("Bearer " + SEGREDO));
        assertThrows(ErroNegocio.class, () -> borda.exigir(null));
        assertThrows(ErroNegocio.class, () -> borda.exigir("Bearer outro"));
    }

    @Test
    void segredoCurtoFechaEmVezDeAbrir() {
        assertThrows(ErroNegocio.class, () -> new SegredoDaBorda(Optional.of("curto"), true).exigir("Bearer curto"));
    }

    @Test
    void naLojaPublicaFaltarOSegredoImpedeASubida() {
        assertThrows(IllegalStateException.class, () -> new SegredoDaBorda(Optional.empty(), true));
    }
}
