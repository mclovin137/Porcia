package porcia.pedidos.pedido.actor;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.pedido.builder.PedidoBuilder;
import porcia.pedidos.pedido.dominio.DadosDaCompra;
import porcia.pedidos.pedido.dominio.Pedido;
import porcia.pedidos.pedido.dominio.PedidoEmAberto;
import porcia.pedidos.pedido.dominio.Visitante;
import porcia.pedidos.pedido.dto.CompraDTO;
import porcia.pedidos.pedido.dto.PedidoDTO;
import porcia.pedidos.pedido.dto.VisitanteDTO;

/** Primeiro reserva o estoque, depois cobra. */
@ApplicationScoped
public class ComprarActor {

    /** {@code novo} é falso quando a chave já tinha um pedido. */
    public record Resultado(PedidoDTO pedido, boolean novo) {
    }

    private static final Logger REGISTRO = Logger.getLogger(ComprarActor.class);

    private final ReservarPedidoActor reservar;
    private final CobrarPedidoActor cobrar;
    private final ConsultarPedidoActor consultar;
    private final ICarrinhoDAO carrinhos;
    private final PedidoBuilder builder;
    private final boolean simulacao;

    ComprarActor(ReservarPedidoActor reservar, CobrarPedidoActor cobrar, ConsultarPedidoActor consultar, ICarrinhoDAO carrinhos,
                 PedidoBuilder builder, @ConfigProperty(name = "porcia.pagamento.simulacao") boolean simulacao) {
        this.reservar = reservar;
        this.cobrar = cobrar;
        this.consultar = consultar;
        this.carrinhos = carrinhos;
        this.builder = builder;
        this.simulacao = simulacao;
    }

    /** {@code visitante} vem da borda e só serve para o teto de unidades. */
    public Resultado executar(VisitanteDTO visitante, String sessao, String chave, CompraDTO compra) {
        DadosDaCompra dados = builder.dados(compra, simulacao);
        ReservarPedidoActor.Reserva reserva = reservar.executar(new Visitante(visitante.marca(), visitante.vizinhanca()), sessao, chave, dados);
        Pedido pedido = reserva.pedido();
        if (!reserva.novo()) {
            return new Resultado(builder.resposta(pedido), false);
        }
        esvaziar(sessao, pedido);
        cobrar.executar(new PedidoEmAberto(pedido.id(), pedido.totalCentavos(), dados.cenario(), false));
        return new Resultado(consultar.executar(sessao, pedido.id()), true);
    }

    /** O pedido já existe: se a limpeza falhar, sobra só um carrinho cheio, que não vale repetir a compra. */
    private void esvaziar(String sessao, Pedido pedido) {
        try {
            carrinhos.remover(sessao, pedido.itens().stream().map(Pedido.Item::produtoId).toList());
        } catch (RuntimeException e) {
            REGISTRO.warnf("carrinho não esvaziado: %s", e.getMessage());
        }
    }
}
