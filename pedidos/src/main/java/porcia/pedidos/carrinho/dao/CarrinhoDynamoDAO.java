package porcia.pedidos.carrinho.dao;

import java.time.Clock;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/** Uma linha por produto: duas abas mexendo no mesmo carrinho não apagam a mudança uma da outra. */
public class CarrinhoDynamoDAO implements ICarrinhoDAO {

    private final DynamoDbClient dynamo;
    private final String tabela;
    private final Duration validade;
    private final Clock relogio;

    public CarrinhoDynamoDAO(DynamoDbClient dynamo, String tabela, Duration validade, Clock relogio) {
        this.dynamo = dynamo;
        this.tabela = tabela;
        this.validade = validade;
        this.relogio = relogio;
    }

    /** O filtro é necessário: o DynamoDB pode levar dias para apagar o que venceu. */
    @Override
    public List<ItemCarrinho> ler(String sessao) {
        return dynamo.query(r -> r.tableName(tabela).consistentRead(true).keyConditionExpression("sessao = :s").filterExpression("vence_em > :agora")
                        .expressionAttributeValues(Map.of(":s", texto(sessao), ":agora", numero(relogio.instant().getEpochSecond()))))
                .items().stream().map(i -> new ItemCarrinho(Long.parseLong(i.get("produto").n()), Integer.parseInt(i.get("quantidade").n()),
                        Integer.parseInt(i.get("preco").n()))).toList();
    }

    @Override
    public void gravar(String sessao, ItemCarrinho item) {
        long venceEm = relogio.instant().plus(validade).getEpochSecond();
        dynamo.putItem(r -> r.tableName(tabela).item(Map.of("sessao", texto(sessao), "produto", numero(item.produtoId()), "quantidade",
                numero(item.quantidade()), "preco", numero(item.precoCentavos()), "vence_em", numero(venceEm))));
    }

    @Override
    public void remover(String sessao, Collection<Long> produtos) {
        for (Long produto : produtos) {
            dynamo.deleteItem(r -> r.tableName(tabela).key(Map.of("sessao", texto(sessao), "produto", numero(produto))));
        }
    }

    private static AttributeValue texto(String valor) {
        return AttributeValue.fromS(valor);
    }

    private static AttributeValue numero(long valor) {
        return AttributeValue.fromN(Long.toString(valor));
    }

    /** O DynamoDB apaga sozinho, pelo prazo gravado em cada item. */
    @Override
    public void apagarVencidos() {
        // nada a fazer aqui
    }
}
