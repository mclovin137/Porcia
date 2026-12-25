package porcia.pedidos;

import java.util.UUID;

interface Correio {

    void confirmar(UUID pedido, String email, String assunto, String texto);
}
