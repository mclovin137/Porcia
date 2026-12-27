package porcia.pedidos.configuracao;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.mailer.Mailer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.Banco;
import porcia.comum.evento.integracao.IPublicador;
import porcia.comum.evento.integracao.PublicadorSqs;
import porcia.pagamento.cobranca.actor.CancelarCobrancaActor;
import porcia.pagamento.cobranca.actor.CobrarActor;
import porcia.pedidos.aviso.integracao.CorreioSimulado;
import porcia.pedidos.aviso.integracao.CorreioSmtp;
import porcia.pedidos.aviso.integracao.ICorreio;
import porcia.pedidos.carrinho.dao.CarrinhoDynamoDAO;
import porcia.pedidos.carrinho.dao.CarrinhoPostgresDAO;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.evento.actor.TratarEventoActor;
import porcia.pedidos.evento.integracao.ConsumidorSqs;
import porcia.pedidos.evento.integracao.IConsumidor;
import porcia.pedidos.evento.integracao.PublicadorDireto;
import porcia.pedidos.frete.integracao.ITransporte;
import porcia.pedidos.frete.integracao.TransporteNoAriel;
import porcia.pedidos.frete.integracao.TransportePorTabela;
import porcia.pedidos.pagamento.integracao.IPagamento;
import porcia.pedidos.pagamento.integracao.PagamentoEmbutido;
import porcia.pedidos.pagamento.integracao.PagamentoHttp;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.apache5.Apache5HttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sqs.SqsClient;

/** Escolhe por configuração a implementação de cada interface: ambiente local completo ou loja pública. Nada aqui abre conexão à toa. */
class Montagem {

    private static final int CONEXOES = 100;

    private final URI endereco;
    private final Region regiao;
    private final AwsCredentialsProvider credenciais = DefaultCredentialsProvider.builder().build();

    Montagem(@ConfigProperty(name = "porcia.aws.endereco") URI endereco, @ConfigProperty(name = "porcia.aws.regiao") String regiao) {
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
    ICarrinhoDAO carrinhos(@ConfigProperty(name = "porcia.carrinho.onde") String onde, @ConfigProperty(name = "porcia.carrinho.tabela") String tabela,
                        @ConfigProperty(name = "porcia.carrinho.validade") Duration validade, Banco banco, Clock relogio) {
        return switch (onde) {
            case "dynamodb" -> new CarrinhoDynamoDAO(DynamoDbClient.builder().endpointOverride(endereco).region(regiao).credentialsProvider(credenciais)
                    .httpClientBuilder(Apache5HttpClient.builder().maxConnections(CONEXOES)).build(), tabela, validade, relogio);
            case "postgres" -> new CarrinhoPostgresDAO(banco, validade, relogio);
            default -> throw new IllegalArgumentException("porcia.carrinho.onde desconhecido: " + onde);
        };
    }

    @Produces
    @ApplicationScoped
    IPagamento pagamento(@ConfigProperty(name = "porcia.pagamento.onde") String onde, @ConfigProperty(name = "porcia.pagamento.url") URI url,
                        CobrarActor cobrar, CancelarCobrancaActor cancelar, ObjectMapper json) {
        return switch (onde) {
            case "http" -> new PagamentoHttp(url, json);
            case "embutido" -> new PagamentoEmbutido(cobrar, cancelar);
            default -> throw new IllegalArgumentException("porcia.pagamento.onde desconhecido: " + onde);
        };
    }

    @Produces
    @ApplicationScoped
    IPublicador publicador(@ConfigProperty(name = "porcia.eventos.destino") String destino, @ConfigProperty(name = "porcia.eventos.fila-pedidos") String fila,
                          SqsClient sqs, ObjectMapper json, TratarEventoActor tratar) {
        return switch (destino) {
            case "sqs" -> new PublicadorSqs(sqs, json, fila);
            case "direto" -> new PublicadorDireto(tratar::executar);
            default -> throw new IllegalArgumentException("porcia.eventos.destino desconhecido: " + destino);
        };
    }

    /** Um por fila. Na loja pública não há fila, e a lista fica vazia. */
    @Produces
    @Singleton
    List<IConsumidor> consumidores(@ConfigProperty(name = "porcia.eventos.destino") String destino,
                                   @ConfigProperty(name = "porcia.eventos.fila-produtos") String filaProdutos,
                                   @ConfigProperty(name = "porcia.eventos.fila-pedidos") String filaPedidos,
                                   SqsClient sqs, ObjectMapper json, TratarEventoActor tratar) {
        if (!"sqs".equals(destino)) {
            return List.of();
        }
        return List.of(new ConsumidorSqs(sqs, json, filaProdutos, tratar::executar), new ConsumidorSqs(sqs, json, filaPedidos, tratar::executar));
    }

    @Produces
    @ApplicationScoped
    ICorreio correio(@ConfigProperty(name = "porcia.avisos.canal") String canal, Mailer mailer) {
        return switch (canal) {
            case "smtp" -> new CorreioSmtp(mailer);
            case "simulado" -> new CorreioSimulado();
            default -> throw new IllegalArgumentException("porcia.avisos.canal desconhecido: " + canal);
        };
    }

    @Produces
    @ApplicationScoped
    ITransporte transporte(IConfiguracaoDoFrete c, ObjectMapper json) {
        return switch (c.onde()) {
            case "desligado", "tabela" -> new TransportePorTabela();
            case "ariel" -> new TransporteNoAriel(c, json);
            default -> throw new IllegalArgumentException("porcia.frete.onde desconhecido: " + c.onde());
        };
    }
}
