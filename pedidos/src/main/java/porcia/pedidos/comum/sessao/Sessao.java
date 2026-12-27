package porcia.pedidos.comum.sessao;

import jakarta.enterprise.context.RequestScoped;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import porcia.pedidos.pedido.dto.VisitanteDTO;

/** O banco só conhece o resumo do cookie: quem lê o banco não consegue assumir a sessão de ninguém. */
@RequestScoped
public class Sessao {

    private String id;
    private VisitanteDTO visitante;

    public void definir(String cookie) {
        try {
            id = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(cookie.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public void identificar(VisitanteDTO quem) {
        visitante = quem;
    }

    public VisitanteDTO visitante() {
        return visitante;
    }

    public String id() {
        return id;
    }
}
