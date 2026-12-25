package porcia.pagamento.cobranca.dominio;

/** Há no máximo uma por pedido, e a primeira decisão gravada vale para sempre. */
public record Cobranca(Situacao situacao, long valorCentavos) {
}
