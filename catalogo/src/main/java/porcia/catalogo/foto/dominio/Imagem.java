package porcia.catalogo.foto.dominio;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;

/** O tipo sai dos primeiros bytes do arquivo, nunca do que o pedido declara. SVG fica de fora porque pode carregar script. */
public record Imagem(String tipo, String extensao) {

    public static final int MAXIMO = 2 * 1024 * 1024;

    public static Imagem reconhecer(byte[] b) {
        if (b.length > MAXIMO) {
            throw new ErroNegocio(MotivoDaRecusa.GRANDE_DEMAIS, "FOTO_GRANDE", "A foto pode ter até 2 MB");
        }
        if (comeca(b, 0, 0xFF, 0xD8, 0xFF)) {
            return new Imagem("image/jpeg", "jpg");
        }
        if (comeca(b, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return new Imagem("image/png", "png");
        }
        if (comeca(b, 0, 'R', 'I', 'F', 'F') && comeca(b, 8, 'W', 'E', 'B', 'P')) {
            return new Imagem("image/webp", "webp");
        }
        throw new ErroNegocio(MotivoDaRecusa.FORMATO_NAO_ACEITO, "FOTO_INVALIDA", "Envie uma foto JPEG, PNG ou WebP");
    }

    /** A chave muda com o conteúdo: trocar a foto nunca reaproveita um endereço em cache. */
    public String chave(long produtoId, byte[] conteudo) {
        try {
            String resumo = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo), 0, 12);
            return "produtos/" + produtoId + "/" + resumo + "." + extensao;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean comeca(byte[] b, int inicio, int... esperado) {
        if (b.length < inicio + esperado.length) {
            return false;
        }
        for (int i = 0; i < esperado.length; i++) {
            if ((b[inicio + i] & 0xFF) != esperado[i]) {
                return false;
            }
        }
        return true;
    }
}
