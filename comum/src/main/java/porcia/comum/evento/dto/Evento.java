package porcia.comum.evento.dto;

import java.util.UUID;

/** Envelope do que sai pela outbox. O {@code id} é o que permite a quem consome descartar repetição. */
public record Evento(UUID id, String tipo, String corpo) {
}
