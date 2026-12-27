package porcia.catalogo.configuracao;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.annotations.RegisterForReflection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import java.net.URI;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.catalogo.evento.integracao.PublicadorHttp;
import porcia.catalogo.foto.integracao.ArmazemDeFotosEstaticas;
import porcia.catalogo.foto.integracao.ArmazemDeFotosS3;
import porcia.catalogo.foto.integracao.IArmazemDeFotos;
import porcia.comum.ErroDTO;
import porcia.comum.evento.dto.EventoDTO;
import porcia.comum.evento.dto.ProdutoAlterado;
import porcia.comum.evento.integracao.IPublicador;
import porcia.comum.evento.integracao.PublicadorSqs;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.sqs.SqsClient;

/** Liga cada interface à implementação escolhida em {@code porcia.fotos.origem} e {@code porcia.eventos.destino}. */
// A fábrica de TLS só aparece no endereço do banco, por nome: sem isto o binário nativo não a encontra.
@RegisterForReflection(targets = {EventoDTO.class, ProdutoAlterado.class, ErroDTO.class}, classNames = "org.postgresql.ssl.DefaultJavaSSLFactory")
class Montagem {

    private static final S3Configuration POR_CAMINHO = S3Configuration.builder().pathStyleAccessEnabled(true).build();

    private final URI endereco;
    private final Region regiao;
    private final AwsCredentialsProvider credenciais = DefaultCredentialsProvider.builder().build();

    Montagem(@ConfigProperty(name = "porcia.aws.endereco") URI endereco, @ConfigProperty(name = "porcia.aws.regiao") String regiao) {
        this.endereco = endereco;
        this.regiao = Region.of(regiao);
    }

    @Produces
    @ApplicationScoped
    IArmazemDeFotos fotos(IConfiguracaoDasFotos c) {
        return switch (c.origem()) {
            case "s3" -> new ArmazemDeFotosS3(
                    S3Client.builder().endpointOverride(endereco).region(regiao).credentialsProvider(credenciais)
                            .serviceConfiguration(POR_CAMINHO).httpClientBuilder(UrlConnectionHttpClient.builder()).build(),
                    S3Presigner.builder().endpointOverride(c.enderecoPublico()).region(regiao).credentialsProvider(credenciais)
                            .serviceConfiguration(POR_CAMINHO).build(),
                    c.balde(), c.validade());
            case "estaticas" -> new ArmazemDeFotosEstaticas(c.prefixoEstatico());
            default -> throw new IllegalArgumentException("porcia.fotos.origem desconhecida: " + c.origem());
        };
    }

    @Produces
    @ApplicationScoped
    IPublicador publicador(IConfiguracaoDosEventos c, ObjectMapper json) {
        return switch (c.destino()) {
            case "sqs" -> {
                SqsClient sqs = SqsClient.builder().endpointOverride(endereco).region(regiao).credentialsProvider(credenciais)
                        .httpClientBuilder(UrlConnectionHttpClient.builder()).build();
                yield new PublicadorSqs(sqs, json, c.fila());
            }
            case "http" -> new PublicadorHttp(c.url().orElseThrow(), c.token().orElseThrow(), json);
            default -> throw new IllegalArgumentException("porcia.eventos.destino desconhecido: " + c.destino());
        };
    }
}
