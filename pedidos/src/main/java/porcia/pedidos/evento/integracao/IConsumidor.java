package porcia.pedidos.evento.integracao;

/** Uma fila de eventos sendo lida. Roda numa linha própria até ser parada. */
public interface IConsumidor extends Runnable {

    String fila();

    /** Termina a mensagem em andamento e não pega outra. */
    void parar();
}
