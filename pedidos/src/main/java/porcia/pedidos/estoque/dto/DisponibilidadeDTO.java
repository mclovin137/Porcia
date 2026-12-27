package porcia.pedidos.estoque.dto;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Map;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

/** Faixa de estoque por produto. No JSON é um objeto cuja chave é o id do produto. */
@Schema(type = SchemaType.OBJECT, additionalProperties = String.class)
public record DisponibilidadeDTO(@JsonValue @Schema(hidden = true) Map<Long, String> faixas) {
}
