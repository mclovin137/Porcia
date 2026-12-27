package porcia.catalogo;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;
import porcia.comum.ContratoVersionado;
import porcia.comum.Nuvem;

@QuarkusTest
@QuarkusTestResource(Nuvem.class)
class ContratoTest {

    @Test
    void openapiVersionadoEhODoCodigo() throws Exception {
        ContratoVersionado.conferir("catalogo");
    }
}
