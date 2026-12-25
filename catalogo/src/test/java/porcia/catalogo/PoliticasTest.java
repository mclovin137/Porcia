package porcia.catalogo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import java.net.URI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import porcia.comum.Nuvem;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.sqs.SqsClient;

/** Cada serviço alcança só o que a política dele descreve em {@code infra/aws/politicas}. */
@QuarkusTest
@QuarkusTestResource(Nuvem.class)
class PoliticasTest {

    private static StaticCredentialsProvider credencial(String servico) {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(Nuvem.chave(servico)[0], Nuvem.chave(servico)[1]));
    }

    private static S3Client s3(String servico) {
        return S3Client.builder().endpointOverride(URI.create(Nuvem.endereco())).region(Region.US_EAST_1).forcePathStyle(true)
                .credentialsProvider(credencial(servico)).build();
    }

    private static SqsClient sqs(String servico) {
        return SqsClient.builder().endpointOverride(URI.create(Nuvem.endereco())).region(Region.US_EAST_1).credentialsProvider(credencial(servico)).build();
    }

    private static void negado(Executable acao) {
        String codigo = assertThrows(AwsServiceException.class, acao).awsErrorDetails().errorCode();
        assertTrue(codigo.contains("AccessDenied"), codigo);
    }

    @Test
    void catalogoSoEscreveFotoDeProdutoENaoListaNemApaga() {
        assertDoesNotThrow(() -> s3("catalogo").putObject(r -> r.bucket("porcia-fotos").key("produtos/1/x.png"), RequestBody.fromString("x")));
        negado(() -> s3("catalogo").putObject(r -> r.bucket("porcia-fotos").key("outra/x.png"), RequestBody.fromString("x")));
        negado(() -> s3("catalogo").deleteObject(r -> r.bucket("porcia-fotos").key("produtos/1/x.png")));
        negado(() -> s3("catalogo").listObjectsV2(r -> r.bucket("porcia-fotos")));
    }

    @Test
    void catalogoNaoLeFilasEPedidosNaoAlcancaFotos() {
        String fila = sqs("catalogo").getQueueUrl(r -> r.queueName("porcia-produtos")).queueUrl();
        assertDoesNotThrow(() -> sqs("catalogo").sendMessage(r -> r.queueUrl(fila).messageBody("oi")));
        negado(() -> sqs("catalogo").receiveMessage(r -> r.queueUrl(fila)));
        negado(() -> sqs("catalogo").sendMessage(r -> r.queueUrl(fila.replace("produtos", "pedidos")).messageBody("oi")));
        negado(() -> s3("pedidos").getObject(r -> r.bucket("porcia-fotos").key("produtos/1/x.png")));
    }
}
