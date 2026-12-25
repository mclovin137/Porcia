package porcia.pedidos;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.Banco;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.apache5.Apache5HttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sqs.SqsClient;

/** Clientes da AWS e a escolha de cada implementação. Nada aqui abre conexão se a configuração não usar a AWS. */
class Aws {

    private static final int CONEXOES = 100;

    private final URI endereco;
    private final Region regiao;
    private final AwsCredentialsProvider credenciais = DefaultCredentialsProvider.builder().build();

    Aws(@ConfigProperty(name = "porcia.aws.endereco") URI endereco, @ConfigProperty(name = "porcia.aws.regiao") String regiao) {
        this.endereco = endereco;
        this.regiao = Region.of(regiao);
    }

    @Produces
    @ApplicationScoped
    Clock relogio() {
        return Clock.systemUTC();
    }

    @Produces
    @ApplicationScoped
    SqsClient sqs() {
        return SqsClient.builder().endpointOverride(endereco).region(regiao).credentialsProvider(credenciais)
                .httpClientBuilder(Apache5HttpClient.builder()).build();
    }

    @Produces
    @ApplicationScoped
    Carrinhos carrinhos(@ConfigProperty(name = "porcia.carrinho.onde") String onde, @ConfigProperty(name = "porcia.carrinho.tabela") String tabela,
                        @ConfigProperty(name = "porcia.carrinho.validade") Duration validade, Banco banco, Clock relogio) {
        return switch (onde) {
            case "dynamodb" -> new CarrinhosNoDynamo(DynamoDbClient.builder().endpointOverride(endereco).region(regiao).credentialsProvider(credenciais)
                    .httpClientBuilder(Apache5HttpClient.builder().maxConnections(CONEXOES)).build(), tabela, validade, relogio);
            case "postgres" -> new CarrinhosNoPostgres(banco, validade, relogio);
            default -> throw new IllegalArgumentException("porcia.carrinho.onde desconhecido: " + onde);
        };
    }
}
