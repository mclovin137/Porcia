package porcia.pedidos;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import porcia.comum.Banco;
import porcia.comum.Nuvem;
import porcia.pedidos.carrinho.dao.CarrinhoDynamoDAO;
import porcia.pedidos.carrinho.dao.CarrinhoPostgresDAO;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

/** O mesmo contrato para as duas implementações: a loja local usa DynamoDB e a pública usa PostgreSQL. */
@QuarkusTest
@QuarkusTestResource(value = Nuvem.class, initArgs = @ResourceArg(name = "servico", value = "pedidos"))
class CarrinhosTest {

    enum Onde { DYNAMODB, POSTGRES }

    @Inject
    Banco banco;

    private ICarrinhoDAO em(Onde onde, Instant agora) {
        Clock relogio = Clock.fixed(agora, ZoneOffset.UTC);
        Duration umDia = Duration.ofHours(24);
        return onde == Onde.POSTGRES ? new CarrinhoPostgresDAO(banco, umDia, relogio)
                : new CarrinhoDynamoDAO(DynamoDbClient.builder().endpointOverride(URI.create(Nuvem.endereco())).region(Region.US_EAST_1).build(),
                        "porcia-carrinho", umDia, relogio);
    }

    @ParameterizedTest
    @EnumSource
    void guardaTrocaERemove(Onde onde) {
        ICarrinhoDAO c = em(onde, Instant.now());
        String sessao = UUID.randomUUID().toString();
        c.gravar(sessao, new ItemCarrinho(10, 1, 500));
        c.gravar(sessao, new ItemCarrinho(9, 2, 300));
        c.gravar(sessao, new ItemCarrinho(10, 4, 550));
        assertEquals(List.of(new ItemCarrinho(9, 2, 300), new ItemCarrinho(10, 4, 550)), c.ler(sessao), "ordem do id, sem repetir produto");
        c.remover(sessao, List.of(9L, 77L));
        assertEquals(List.of(new ItemCarrinho(10, 4, 550)), c.ler(sessao));
    }

    @ParameterizedTest
    @EnumSource
    void umaSessaoNaoVeAOutra(Onde onde) {
        ICarrinhoDAO c = em(onde, Instant.now());
        String ana = UUID.randomUUID().toString();
        String bia = UUID.randomUUID().toString();
        c.gravar(ana, new ItemCarrinho(1, 1, 100));
        c.gravar(bia, new ItemCarrinho(2, 1, 100));
        c.remover(bia, List.of(1L));
        assertEquals(List.of(new ItemCarrinho(1, 1, 100)), c.ler(ana));
        assertEquals(List.of(new ItemCarrinho(2, 1, 100)), c.ler(bia));
    }

    /** O emulador e o banco ainda guardam a linha; quem esconde é a leitura. */
    @ParameterizedTest
    @EnumSource
    void vencidoNaoApareceEMexerRenova(Onde onde) {
        Instant inicio = Instant.now();
        String sessao = UUID.randomUUID().toString();
        em(onde, inicio).gravar(sessao, new ItemCarrinho(1, 1, 100));
        em(onde, inicio).gravar(sessao, new ItemCarrinho(2, 1, 100));
        em(onde, inicio.plus(Duration.ofHours(23))).gravar(sessao, new ItemCarrinho(2, 3, 100));
        assertEquals(2, em(onde, inicio.plus(Duration.ofHours(23))).ler(sessao).size());
        assertEquals(List.of(new ItemCarrinho(2, 3, 100)), em(onde, inicio.plus(Duration.ofHours(25))).ler(sessao));
    }
}
