package porcia.pagamento;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;
import porcia.comum.ContratoVersionado;

@QuarkusTest
class ContratoTest {

    @Test
    void openapiVersionadoEhODoCodigo() throws Exception {
        ContratoVersionado.conferir("pagamento");
    }
}
