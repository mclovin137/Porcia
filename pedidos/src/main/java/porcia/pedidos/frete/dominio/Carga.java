package porcia.pedidos.frete.dominio;

/** O que será transportado. Frações sempre arredondam para cima, a favor de quem transporta. */
public record Carga(long pesoGramas, long volumeCm3, long valorCentavos) {

    public long pesoKg() {
        return Math.max(1, Math.ceilDiv(pesoGramas, 1000));
    }

    public long cubagemDm3() {
        return Math.max(1, Math.ceilDiv(volumeCm3, 1000));
    }
}
