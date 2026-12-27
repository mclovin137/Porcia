package porcia.pedidos;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;
import porcia.comum.ContratoVersionado;
import porcia.comum.Nuvem;

@QuarkusTest
@QuarkusTestResource(value = Nuvem.class, initArgs = @ResourceArg(name = "servico", value = "pedidos"))
class ContratoTest {

    @Test
    void openapiVersionadoEhODoCodigo() throws Exception {
        ContratoVersionado.conferir("pedidos");
    }
}
