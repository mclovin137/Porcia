package porcia.comum;

import java.util.List;

/** Destino dos eventos: fila SQS, chamada direta ou HTTP, escolhido por configuração. */
public interface Publicador {

    /** Só volta sem erro se todos os eventos foram aceitos pelo destino. */
    void publicar(List<Evento> eventos);
}
