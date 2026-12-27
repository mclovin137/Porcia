package porcia.comum.evento.dao;

import java.util.List;
import porcia.comum.evento.dto.EventoDTO;

public interface IOutboxDAO {

    /** Chamar dentro da transação que faz a mudança. */
    void gravar(EventoDTO evento);

    /** Trava as linhas até o fim da transação. Outra réplica pula estas e pega as seguintes. */
    List<EventoDTO> travarPendentes(int limite);

    void marcarEnviados(List<EventoDTO> eventos);

    int apagarAntigos();
}
