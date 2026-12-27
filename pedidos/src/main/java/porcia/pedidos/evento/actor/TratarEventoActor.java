package porcia.pedidos.evento.actor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.evento.dto.EventoDTO;
import porcia.comum.evento.dto.PedidoConfirmado;
import porcia.comum.evento.dto.ProdutoAlterado;
import porcia.pedidos.aviso.actor.AvisarConfirmacaoActor;
import porcia.pedidos.produto.actor.AtualizarCopiaActor;

/** O que fazer com cada evento, venha ele da fila, de uma chamada HTTP ou da própria outbox. Tratar duas vezes tem o efeito de uma. */
@ApplicationScoped
public class TratarEventoActor {

    private final ObjectMapper json;
    private final AtualizarCopiaActor atualizarCopia;
    private final AvisarConfirmacaoActor avisar;

    TratarEventoActor(ObjectMapper json, AtualizarCopiaActor atualizarCopia, AvisarConfirmacaoActor avisar) {
        this.json = json;
        this.atualizarCopia = atualizarCopia;
        this.avisar = avisar;
    }

    public void executar(EventoDTO e) {
        switch (e.tipo()) {
            case "ProdutoAlterado" -> atualizarCopia.executar(ler(e, ProdutoAlterado.class));
            case "PedidoConfirmado" -> avisar.executar(ler(e, PedidoConfirmado.class).pedidoId());
            default -> throw new IllegalArgumentException("evento desconhecido: " + e.tipo());
        }
    }

    private <T> T ler(EventoDTO e, Class<T> tipo) {
        try {
            return json.readValue(e.corpo(), tipo);
        } catch (JsonProcessingException erro) {
            throw new IllegalArgumentException("evento ilegível: " + e.id(), erro);
        }
    }
}
