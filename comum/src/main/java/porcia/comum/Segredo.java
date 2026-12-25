package porcia.comum;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;

/** Compara o cabeçalho Authorization com um token configurado, em tempo constante. Token ausente ou curto recusa tudo. */
public final class Segredo {

    private static final int TAMANHO_MINIMO = 24;

    private final byte[] esperado;

    public Segredo(Optional<String> token) {
        this.esperado = token.filter(t -> t.length() >= TAMANHO_MINIMO).map(t -> ("Bearer " + t).getBytes(StandardCharsets.UTF_8)).orElse(null);
    }

    public void exigir(String autorizacao) {
        if (esperado == null || autorizacao == null || !MessageDigest.isEqual(esperado, autorizacao.getBytes(StandardCharsets.UTF_8))) {
            throw new ErroNegocio(MotivoDaRecusa.NAO_AUTORIZADO, "NAO_AUTORIZADO", "Token ausente ou inválido");
        }
    }
}
