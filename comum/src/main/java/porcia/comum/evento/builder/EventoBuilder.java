package porcia.comum.evento.builder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.comum.evento.dto.Evento;

/** O nome da classe é o tipo do evento, e o corpo é o JSON dela: renomear uma dessas classes muda o contrato entre os serviços. */
@ApplicationScoped
public class EventoBuilder {

    private final ObjectMapper json;

    public EventoBuilder(ObjectMapper json) {
        this.json = json;
    }

    public Evento montar(Object conteudo) {
        try {
            return new Evento(UUID.randomUUID(), conteudo.getClass().getSimpleName(), json.writeValueAsString(conteudo));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("evento não serializável", e);
        }
    }
}
