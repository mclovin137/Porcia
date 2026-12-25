package porcia.pedidos;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.Evento;
import porcia.comum.eventos.ProdutoAlterado;

/** O que fazer com cada evento, venha ele da fila, de uma chamada HTTP ou da própria outbox. Tratar duas vezes tem o efeito de uma. */
@ApplicationScoped
class Tratador {

    private final ObjectMapper json;
    private final CopiaDoCatalogo catalogo;

    Tratador(ObjectMapper json, CopiaDoCatalogo catalogo) {
        this.json = json;
        this.catalogo = catalogo;
    }

    void tratar(Evento e) {
        switch (e.tipo()) {
            case "ProdutoAlterado" -> catalogo.aplicar(ler(e, ProdutoAlterado.class));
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
