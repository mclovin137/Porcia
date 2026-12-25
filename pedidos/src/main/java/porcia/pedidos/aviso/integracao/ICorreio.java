package porcia.pedidos.aviso.integracao;

import java.util.UUID;

public interface ICorreio {

    void confirmar(UUID pedido, String email, String assunto, String texto);
}
