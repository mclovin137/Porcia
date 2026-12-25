package porcia.comum;

/** Por que o pedido foi recusado, sem falar de HTTP. {@code Erros} traduz cada motivo para um status. */
public enum MotivoDaRecusa {
    NAO_AUTORIZADO, NAO_ENCONTRADO, CONFLITO, GRANDE_DEMAIS, FORMATO_NAO_ACEITO, SEM_SENTIDO, MUITAS_CHAMADAS
}
