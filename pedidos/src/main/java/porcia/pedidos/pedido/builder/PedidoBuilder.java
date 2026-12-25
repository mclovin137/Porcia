package porcia.pedidos.pedido.builder;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import porcia.pedidos.pedido.dominio.DadosDaCompra;
import porcia.pedidos.pedido.dominio.Pedido;
import porcia.pedidos.pedido.dto.CompraDTO;
import porcia.pedidos.pedido.dto.PedidoDTO;

@ApplicationScoped
public class PedidoBuilder {

    /** Fora da simulação, o cenário que veio no pedido é ignorado. */
    public DadosDaCompra dados(CompraDTO c, boolean simulacao) {
        return new DadosDaCompra(c.email(), c.totalCentavos(), simulacao ? c.cenario() : null, c.uf());
    }

    public PedidoDTO resposta(Pedido p) {
        List<PedidoDTO.Item> itens = p.itens().stream().map(i -> new PedidoDTO.Item(i.produtoId(), i.nome(), i.quantidade(), i.precoCentavos())).toList();
        return new PedidoDTO(p.id(), p.estado(), itens, p.freteCentavos(), p.totalCentavos(), p.validade(), p.criadoEm(), p.avisadoEm());
    }
}
