package porcia.comum;

import java.util.Map;

/** Recusa esperada, com um código estável que a loja sabe explicar ao cliente. */
public class ErroNegocio extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final int status;
    private final String codigo;
    private final transient Map<String, Object> detalhe;

    public ErroNegocio(int status, String codigo, String mensagem, Map<String, Object> detalhe) {
        super(mensagem, null, false, false);
        this.status = status;
        this.codigo = codigo;
        this.detalhe = detalhe;
    }

    public ErroNegocio(int status, String codigo, String mensagem) {
        this(status, codigo, mensagem, Map.of());
    }

    public static ErroNegocio naoEncontrado(String oque) {
        return new ErroNegocio(404, "NAO_ENCONTRADO", oque + " não encontrado");
    }

    public int status() {
        return status;
    }

    public String codigo() {
        return codigo;
    }

    public record Corpo(String codigo, String mensagem, Map<String, Object> detalhe) {
    }

    public Corpo corpo() {
        return new Corpo(codigo, getMessage(), detalhe);
    }
}
