package porcia.pedidos.evento.dao;

import java.util.UUID;

public interface IInboxDAO {

    boolean conhece(UUID evento);

    /**
     * Chamar na transação do efeito. Falso se o evento já foi tratado. Quando ele chega duas vezes ao mesmo tempo, a segunda chamada espera a primeira
     * terminar: se ela gravou, devolve falso; se desistiu, a segunda segue.
     */
    boolean registrar(UUID evento, String tipo);

    /** Trinta dias, o dobro do que a fila de descarte guarda uma mensagem. */
    int apagarAntigos();
}
