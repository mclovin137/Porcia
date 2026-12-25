package porcia.pedidos.fila.dominio;

/** {@code posicao} é quantas pessoas ainda passam antes, contando esta. */
public record Lugar(boolean liberado, long posicao, long esperaSegundos) {

    public static final Lugar LIVRE = new Lugar(true, 0, 0);

    public static Lugar esperando(long posicao, int liberadosPorSegundo) {
        return new Lugar(false, posicao, 1 + posicao / liberadosPorSegundo);
    }
}
