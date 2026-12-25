package porcia.pedidos.pedido.service;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pagamento.cobranca.dominio.Situacao;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.pedido.dominio.DadosDaCompra;
import porcia.pedidos.pedido.dominio.EstadoDoPedido;
import porcia.pedidos.pedido.dominio.Pedido;
import porcia.pedidos.pedido.dominio.PedidoGravado;
import porcia.pedidos.pedido.dominio.UnidadesLevadas;
import porcia.pedidos.pedido.helper.ResumoHelper;
import porcia.pedidos.produto.dominio.ProdutoCopia;

@ApplicationScoped
public class PedidoService {

    /** Os itens saem na ordem do id do produto, e é essa ordem que impede dois pedidos de travarem um ao outro. */
    public List<Pedido.Item> comPrecoAtual(List<ItemCarrinho> carrinho, Map<Long, ProdutoCopia> produtos) {
        return carrinho.stream().map(i -> item(i, produtos.get(i.produtoId()))).sorted(Comparator.comparingLong(Pedido.Item::produtoId)).toList();
    }

    private static Pedido.Item item(ItemCarrinho i, ProdutoCopia p) {
        if (p == null || !p.ativo()) {
            throw new ErroNegocio(MotivoDaRecusa.CONFLITO, "FORA_DE_LINHA", "Um produto do carrinho saiu de linha", Map.of("produtoId", i.produtoId()));
        }
        return new Pedido.Item(p.id(), p.nome(), i.quantidade(), p.precoCentavos());
    }

    public long total(List<Pedido.Item> itens, long freteCentavos) {
        return freteCentavos + itens.stream().mapToLong(i -> (long) i.precoCentavos() * i.quantidade()).sum();
    }

    /** Nunca cobra um valor que a pessoa não viu. */
    public void conferirTotal(long atual, long aceito) {
        if (atual != aceito) {
            throw new ErroNegocio(MotivoDaRecusa.CONFLITO, "TOTAL_MUDOU", "O total mudou desde que você abriu o carrinho", Map.of("totalCentavos", atual));
        }
    }

    /** A vizinhança inteira leva no máximo o dobro de um visitante. */
    public void conferirTeto(List<Pedido.Item> itens, UnidadesLevadas levadas, int teto) {
        long restantes = Math.max(0, Math.min(teto - levadas.peloVisitante(), 2L * teto - levadas.pelaVizinhanca()));
        if (itens.stream().mapToLong(Pedido.Item::quantidade).sum() > restantes) {
            throw new ErroNegocio(MotivoDaRecusa.CONFLITO, "TETO_DE_UNIDADES", restantes == 0
                    ? "Sua rede já levou o máximo de unidades por dia desta loja de demonstração"
                    : "Hoje sua rede ainda pode levar " + restantes + " unidades desta loja de demonstração", Map.of("teto", teto, "restantes", restantes));
        }
    }

    public String resumir(DadosDaCompra c) {
        return ResumoHelper.sha256(c.email() + "\n" + c.totalCentavos() + "\n" + c.cenario() + "\n" + c.uf());
    }

    public Pedido conferirResumo(PedidoGravado gravado, String resumo) {
        if (!gravado.resumo().equals(resumo)) {
            throw new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "CHAVE_REUTILIZADA", "Esta chave de idempotência já foi usada em outra compra");
        }
        return gravado.pedido();
    }

    public EstadoDoPedido estadoFinal(Situacao situacao) {
        return switch (situacao) {
            case APROVADA -> EstadoDoPedido.CONFIRMADO;
            case RECUSADA -> EstadoDoPedido.RECUSADO;
            case CANCELADA -> EstadoDoPedido.EXPIRADO;
        };
    }
}
