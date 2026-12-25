package porcia.pedidos.pedido.dominio;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** {@code resumo} identifica o conteúdo da compra, para perceber a mesma chave usada com outro conteúdo. {@code visitante} é a marca da borda. */
public record NovoPedido(UUID id, Visitante visitante, String sessao, String chave, String resumo, DadosDaCompra compra, List<Pedido.Item> itens,
                         long freteCentavos, long totalCentavos, OffsetDateTime validade) {
}
