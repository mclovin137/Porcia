package porcia.comum;

import java.util.Map;

/** Recusa esperada, com um código estável que a loja sabe explicar ao cliente. */
public class ErroNegocio extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final MotivoDaRecusa motivo;
    private final String codigo;
    private final transient Map<String, Object> detalhe;

    public ErroNegocio(MotivoDaRecusa motivo, String codigo, String mensagem, Map<String, Object> detalhe) {
        super(mensagem, null, false, false);
        this.motivo = motivo;
        this.codigo = codigo;
        this.detalhe = detalhe;
    }

    public ErroNegocio(MotivoDaRecusa motivo, String codigo, String mensagem) {
        this(motivo, codigo, mensagem, Map.of());
    }

    public static ErroNegocio naoEncontrado(String oque) {
        return new ErroNegocio(MotivoDaRecusa.NAO_ENCONTRADO, "NAO_ENCONTRADO", oque + " não encontrado");
    }

    public MotivoDaRecusa motivo() {
        return motivo;
    }

    public String codigo() {
        return codigo;
    }

    public Map<String, Object> detalhe() {
        return detalhe;
    }
}
