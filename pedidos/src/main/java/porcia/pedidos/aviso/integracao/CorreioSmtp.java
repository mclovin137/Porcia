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
        try {
            mailer.send(Mail.withText(email, assunto, texto).addHeader("Message-ID", "<" + pedido + "@porcia.local>"));
        } catch (RuntimeException e) {
            // A resposta do servidor repete o endereço. Por isso nem a mensagem nem a causa seguem adiante, porque iriam para o log.
            throw new IllegalStateException("o servidor de e-mail não aceitou o aviso do pedido " + pedido + " (" + e.getClass().getSimpleName() + ")");
        }
    }
}
