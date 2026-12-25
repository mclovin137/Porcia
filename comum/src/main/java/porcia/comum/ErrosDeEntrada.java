package porcia.comum;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/** Todo 400 sai com o corpo das outras recusas. A resposta diz o campo e a regra, nunca o valor recebido. */
public class ErrosDeEntrada {

    @ServerExceptionMapper
    public Response validacao(ConstraintViolationException e) {
        Map<String, Object> campos = new TreeMap<>();
        e.getConstraintViolations().forEach(v -> campos.put(ultimo(v.getPropertyPath().toString()), v.getMessage()));
        return recusar(campos);
    }

    /** Tipo errado, valor fora da lista ou campo que o DTO não declara. */
    @ServerExceptionMapper
    public Response leitura(MismatchedInputException e) {
        String campo = e.getPath().stream().map(JsonMappingException.Reference::getFieldName).filter(Objects::nonNull).collect(Collectors.joining("."));
        return recusar(campo.isEmpty() ? Map.of() : Map.of(campo, "não aceito"));
    }

    private static Response recusar(Map<String, Object> campos) {
        return Response.status(400).header("Cache-Control", "no-store").type("application/json")
                .entity(new ErroDTO("ENTRADA_INVALIDA", "Confira os dados enviados", campos)).build();
    }

    private static String ultimo(String caminho) {
        return caminho.substring(caminho.lastIndexOf('.') + 1);
    }
}
