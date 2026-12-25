package porcia.pedidos.frete.dominio;

public record Frete(long centavos, int prazoDias, String transportadora) {

    public static final Frete NENHUM = new Frete(0, 0, "");
}
