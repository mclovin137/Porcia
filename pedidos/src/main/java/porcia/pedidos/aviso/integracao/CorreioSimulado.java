package porcia.pedidos.aviso.integracao;

import java.util.UUID;
import org.jboss.logging.Logger;

/** A loja pública é aberta a qualquer visitante; enviar de verdade permitiria usar a Pórcia para mandar e-mail a terceiros. */
public class CorreioSimulado implements ICorreio {

    private static final Logger REGISTRO = Logger.getLogger(CorreioSimulado.class);

    @Override
    public void confirmar(UUID pedido, String email, String assunto, String texto) {
        REGISTRO.infof("confirmação simulada do pedido %s", pedido);
    }
}
