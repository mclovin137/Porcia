package porcia.pedidos;

import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import java.util.UUID;

class CorreioSmtp implements Correio {

    private final Mailer mailer;

    CorreioSmtp(Mailer mailer) {
        this.mailer = mailer;
    }

    /** O identificador fixo por pedido permite a quem recebe descartar uma repetição. */
    @Override
    public void confirmar(UUID pedido, String email, String assunto, String texto) {
        mailer.send(Mail.withText(email, assunto, texto).addHeader("Message-ID", "<" + pedido + "@porcia.local>"));
    }
}
