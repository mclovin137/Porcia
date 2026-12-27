package porcia.comum.evento.dao;

import java.util.List;
import porcia.comum.evento.dto.Evento;

public interface IOutboxDAO {

    /** Chamar dentro da transação que faz a mudança. */
    void gravar(Evento evento);

    /** Trava as linhas até o fim da transação. Outra réplica pula estas e pega as seguintes. */
    List<Evento> travarPendentes(int limite);

    void marcarEnviados(List<Evento> eventos);

    int apagarAntigos();
}
