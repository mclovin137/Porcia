package porcia.comum;

import java.util.Map;

public record ErroDTO(String codigo, String mensagem, Map<String, Object> detalhe) {
}
