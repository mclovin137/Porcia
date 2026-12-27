package porcia.comum;

import io.quarkus.smallrye.openapi.OpenApiFilter;
import java.util.List;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.Operation;
import org.eclipse.microprofile.openapi.models.PathItem;
import org.eclipse.microprofile.openapi.models.media.Schema;
import org.eclipse.microprofile.openapi.models.security.SecurityScheme;

/** Completa o OpenAPI com o que vale para toda rota e não se vê no método: o corpo das recusas e as portas que pedem token. */
@OpenApiFilter(stages = OpenApiFilter.RunStage.BUILD)
public class ContratoDaApi implements OASFilter {

    private static final String ERRO = "ErroDTO";
    private static final String TOKEN = "token";
    private static final List<String> COM_TOKEN = List.of("/api/v1/admin/", "/interno/");

    @Override
    public void filterOpenAPI(OpenAPI contrato) {
        if (contrato.getComponents() == null) {
            contrato.setComponents(OASFactory.createComponents());
        }
        contrato.getComponents().addSchema(ERRO, erro());
        contrato.getComponents().addSecurityScheme(TOKEN,
                OASFactory.createSecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer"));
        contrato.getPaths().getPathItems().forEach(ContratoDaApi::completar);
    }

    private static void completar(String caminho, PathItem rota) {
        boolean comToken = COM_TOKEN.stream().anyMatch(caminho::startsWith);
        for (Operation operacao : rota.getOperations().values()) {
            operacao.getResponses().addAPIResponse("default", OASFactory.createAPIResponse().description("Recusa, com um código estável").content(
                    OASFactory.createContent().addMediaType("application/json",
                            OASFactory.createMediaType().schema(OASFactory.createSchema().ref(ERRO)))));
            if (comToken) {
                operacao.addSecurityRequirement(OASFactory.createSecurityRequirement().addScheme(TOKEN));
            }
        }
    }

    private static Schema erro() {
        return OASFactory.createSchema().addType(Schema.SchemaType.OBJECT)
                .addProperty("codigo", OASFactory.createSchema().addType(Schema.SchemaType.STRING))
                .addProperty("mensagem", OASFactory.createSchema().addType(Schema.SchemaType.STRING))
                .addProperty("detalhe", OASFactory.createSchema().addType(Schema.SchemaType.OBJECT));
    }
}
