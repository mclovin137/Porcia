package porcia.comum.evento.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

/** Envelope do que sai pela outbox. O {@code id} é o que permite a quem consome descartar repetição. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventoDTO(UUID id, String tipo, String corpo) {
}
