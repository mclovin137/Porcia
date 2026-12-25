package porcia.pedidos;

/** O que será transportado. Frações sempre arredondam para cima, a favor de quem transporta. */
record Carga(long pesoGramas, long volumeCm3, long valorCentavos) {

    long pesoKg() {
        return Math.max(1, Math.ceilDiv(pesoGramas, 1000));
    }

    long cubagemDm3() {
        return Math.max(1, Math.ceilDiv(volumeCm3, 1000));
    }
}
