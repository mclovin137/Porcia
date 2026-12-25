package porcia.catalogo;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Forma única para comparar textos: "Açúcar" e "acucar" ficam iguais. */
final class Texto {

    private static final Pattern MARCAS = Pattern.compile("\\p{M}+");
    private static final Pattern ESPACOS = Pattern.compile("\\s+");

    private Texto() {
    }

    static String normalizar(String texto) {
        String semMarcas = MARCAS.matcher(Normalizer.normalize(texto, Normalizer.Form.NFD)).replaceAll("");
        return ESPACOS.matcher(semMarcas).replaceAll(" ").strip().toLowerCase(Locale.ROOT);
    }

    /** O que a pessoa digitou é texto, não padrão: % e _ perdem o significado especial. */
    static String paraLike(String termo) {
        return "%" + normalizar(termo).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
