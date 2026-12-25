package porcia.pedidos.aviso.integracao;

import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import java.util.UUID;

public class CorreioSmtp implements ICorreio {

    private final Mailer mailer;

    public CorreioSmtp(Mailer mailer) {
        this.mailer = mailer;
    }

    /** O identificador fixo por pedido permite a quem recebe descartar uma repetição. */
    @Override
    public void confirmar(UUID pedido, String email, String assunto, String texto) {
        mailer.send(Mail.withText(email, assunto, texto).addHeader("Message-ID", "<" + pedido + "@porcia.local>"));
    }
}
