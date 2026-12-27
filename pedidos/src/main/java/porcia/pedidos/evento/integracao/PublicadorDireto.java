package porcia.pedidos.evento.integracao;

import io.quarkus.narayana.jta.QuarkusTransaction;
import java.util.List;
import java.util.function.Consumer;
import porcia.comum.evento.dto.EventoDTO;
import porcia.comum.evento.integracao.IPublicador;

/** Trata os eventos no próprio processo. Fora da transação da outbox: o que já foi enviado não pode ser desfeito se o evento seguinte falhar. */
public class PublicadorDireto implements IPublicador {

    private final Consumer<EventoDTO> tratador;

    public PublicadorDireto(Consumer<EventoDTO> tratador) {
        this.tratador = tratador;
    }

    @Override
    public void publicar(List<EventoDTO> eventos) {
        eventos.forEach(e -> QuarkusTransaction.suspendingExisting().run(() -> tratador.accept(e)));
    }
}
