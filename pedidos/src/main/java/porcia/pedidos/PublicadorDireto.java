package porcia.pedidos;

import io.quarkus.narayana.jta.QuarkusTransaction;
import java.util.List;
import porcia.comum.evento.dto.Evento;
import porcia.comum.evento.integracao.IPublicador;

/** Trata os eventos no próprio processo. Fora da transação da outbox: o que já foi enviado não pode ser desfeito se o evento seguinte falhar. */
class PublicadorDireto implements IPublicador {

    private final Tratador tratador;

    PublicadorDireto(Tratador tratador) {
        this.tratador = tratador;
    }

    @Override
    public void publicar(List<Evento> eventos) {
        eventos.forEach(e -> QuarkusTransaction.suspendingExisting().run(() -> tratador.tratar(e)));
    }
}
