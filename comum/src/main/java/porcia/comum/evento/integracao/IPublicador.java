package porcia.comum.evento.integracao;

import java.util.List;
import porcia.comum.evento.dto.EventoDTO;

/** Destino dos eventos: fila SQS, chamada direta ou HTTP, escolhido por configuração. */
public interface IPublicador {

    /** Só volta sem erro se todos os eventos foram aceitos pelo destino. */
    void publicar(List<EventoDTO> eventos);
}
