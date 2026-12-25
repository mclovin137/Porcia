package porcia.pedidos.evento.actor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.evento.dto.Evento;
import porcia.comum.evento.dto.PedidoConfirmado;
import porcia.comum.evento.dto.ProdutoAlterado;
import porcia.pedidos.CopiaDoCatalogo;
import porcia.pedidos.aviso.actor.AvisarConfirmacaoActor;

/** O que fazer com cada evento, venha ele da fila, de uma chamada HTTP ou da própria outbox. Tratar duas vezes tem o efeito de uma. */
@ApplicationScoped
public class TratarEventoActor {

    private final ObjectMapper json;
    private final CopiaDoCatalogo catalogo;
    private final AvisarConfirmacaoActor avisar;

    TratarEventoActor(ObjectMapper json, CopiaDoCatalogo catalogo, AvisarConfirmacaoActor avisar) {
        this.json = json;
        this.catalogo = catalogo;
        this.avisar = avisar;
    }

    public void executar(Evento e) {
        switch (e.tipo()) {
            case "ProdutoAlterado" -> catalogo.aplicar(ler(e, ProdutoAlterado.class));
            case "PedidoConfirmado" -> avisar.executar(ler(e, PedidoConfirmado.class).pedidoId());
            default -> throw new IllegalArgumentException("evento desconhecido: " + e.tipo());
        }
    }

    private <T> T ler(Evento e, Class<T> tipo) {
        try {
            return json.readValue(e.corpo(), tipo);
        } catch (JsonProcessingException erro) {
            throw new IllegalArgumentException("evento ilegível: " + e.id(), erro);
        }
    }
}
