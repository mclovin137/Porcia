package porcia.pedidos.pedido.actor;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class ConferirTetoActorTest {

    private static final Duration DIA = Duration.ofHours(24);

    @Test
    void naLojaPublicaFaltarOTetoImpedeASubida() {
        assertThrows(IllegalStateException.class, () -> new ConferirTetoActor(null, null, 0, DIA, true));
        assertThrows(IllegalStateException.class, () -> new ConferirTetoActor(null, null, 20, Duration.ZERO, true));
        assertDoesNotThrow(() -> new ConferirTetoActor(null, null, 20, DIA, true));
        assertDoesNotThrow(() -> new ConferirTetoActor(null, null, 0, DIA, false));
    }
}
