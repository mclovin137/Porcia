package porcia.pedidos.frete.dto;

/** Siglas dos 26 estados e do Distrito Federal, para validar a entrada. */
public final class FormatoDaUf {

    public static final String REGEX = "A[CLMP]|BA|CE|DF|ES|GO|M[AGST]|P[ABEIR]|R[JNORS]|S[CEP]|TO";

    private FormatoDaUf() {
    }
}
