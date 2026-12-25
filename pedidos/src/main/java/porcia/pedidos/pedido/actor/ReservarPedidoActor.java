package porcia.pedidos.pedido.actor;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.Compra;
import porcia.pedidos.Pedido;
import porcia.pedidos.Pedidos;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.estoque.dao.EstoqueDAO;
import porcia.pedidos.fila.actor.ExigirVezActor;
import porcia.pedidos.frete.actor.CotarFreteActor;
import porcia.pedidos.produto.dao.ProdutoCopiaDAO;
import porcia.pedidos.produto.dominio.ProdutoCopia;

/** Transforma o carrinho em pedido, uma vez por chave de idempotência. Aqui o estoque é reservado e nada é cobrado. */
@ApplicationScoped
public class ReservarPedidoActor {

    /** {@code novo} é falso quando a chave já tinha um pedido. */
    public record Resultado(Pedido pedido, boolean novo) {
    }

    private final ICarrinhoDAO carrinhos;
    private final ProdutoCopiaDAO catalogo;
    private final EstoqueDAO estoque;
    private final Pedidos pedidos;
    private final ExigirVezActor exigirVez;
    private final CotarFreteActor cotarFrete;
    private final Duration validade;

    ReservarPedidoActor(ICarrinhoDAO carrinhos, ProdutoCopiaDAO catalogo, EstoqueDAO estoque, Pedidos pedidos, ExigirVezActor exigirVez,
                        CotarFreteActor cotarFrete, @ConfigProperty(name = "porcia.reserva.validade") Duration validade) {
        this.carrinhos = carrinhos;
        this.catalogo = catalogo;
        this.estoque = estoque;
        this.pedidos = pedidos;
        this.exigirVez = exigirVez;
        this.cotarFrete = cotarFrete;
        this.validade = validade;
    }

    public Resultado executar(String sessao, String chave, Compra compra) {
        String resumo = resumir(compra);
        Optional<Resultado> repetido = repetido(sessao, chave, resumo);
        if (repetido.isPresent()) {
            return repetido.get();
        }
        List<ItemCarrinho> carrinho = carrinhos.ler(sessao);
        if (carrinho.isEmpty()) {
            // A chamada gêmea pode ter terminado e esvaziado o carrinho entre as duas leituras acima.
            return repetido(sessao, chave, resumo)
                    .orElseThrow(() -> new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "CARRINHO_VAZIO", "O carrinho está vazio ou venceu"));
        }
        exigirVez.executar(sessao);
        List<Pedido.Item> itens = comPrecoAtual(carrinho);
        long frete = cotarFrete.executar(sessao, compra.uf(), carrinho).centavos();
        conferirTotal(total(itens) + frete, compra.totalCentavos());

        UUID id = UUID.randomUUID();
        boolean criado = QuarkusTransaction.requiringNew().call(() -> reservar(id, sessao, chave, resumo, compra, frete, itens));
        Pedido pedido = pedidos.porChave(sessao, chave).map(g -> conferirResumo(g, resumo)).orElseThrow();
        return new Resultado(pedido, criado);
    }

    private Optional<Resultado> repetido(String sessao, String chave, String resumo) {
        return pedidos.porChave(sessao, chave).map(g -> new Resultado(conferirResumo(g, resumo), false));
    }

    private static Pedido conferirResumo(Pedidos.Gravado g, String resumo) {
        if (!g.resumo().equals(resumo)) {
            throw new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "CHAVE_REUTILIZADA", "Esta chave de idempotência já foi usada em outra compra");
        }
        return g.pedido();
    }

    /** Os itens vêm na ordem do id do produto, e é essa ordem que impede dois pedidos de travarem um ao outro. */
    private boolean reservar(UUID id, String sessao, String chave, String resumo, Compra compra, long frete, List<Pedido.Item> itens) {
        if (!pedidos.criar(id, sessao, chave, resumo, compra, frete, total(itens) + frete, OffsetDateTime.now().plus(validade))) {
            return false;
        }
        for (Pedido.Item item : itens) {
            if (!estoque.reservar(item.produtoId(), item.quantidade())) {
                throw new ErroNegocio(MotivoDaRecusa.CONFLITO, "ESGOTADO", item.nome() + " esgotou", Map.of("produtoId", item.produtoId()));
            }
            pedidos.incluir(id, item);
        }
        return true;
    }

    private List<Pedido.Item> comPrecoAtual(List<ItemCarrinho> carrinho) {
        Map<Long, ProdutoCopia> produtos = catalogo.buscar(carrinho.stream().map(ItemCarrinho::produtoId).toList());
        List<Pedido.Item> itens = new ArrayList<>();
        for (ItemCarrinho i : carrinho) {
            ProdutoCopia p = produtos.get(i.produtoId());
            if (p == null || !p.ativo()) {
                throw new ErroNegocio(MotivoDaRecusa.CONFLITO, "FORA_DE_LINHA", "Um produto do carrinho saiu de linha", Map.of("produtoId", i.produtoId()));
            }
            itens.add(new Pedido.Item(p.id(), p.nome(), i.quantidade(), p.precoCentavos()));
        }
        itens.sort(Comparator.comparingLong(Pedido.Item::produtoId));
        return itens;
    }

    /** Nunca cobra um valor que a pessoa não viu. */
    private static void conferirTotal(long atual, long aceito) {
        if (atual != aceito) {
            throw new ErroNegocio(MotivoDaRecusa.CONFLITO, "TOTAL_MUDOU", "O total mudou desde que você abriu o carrinho", Map.of("totalCentavos", atual));
        }
    }

    private static long total(List<Pedido.Item> itens) {
        return itens.stream().mapToLong(i -> (long) i.precoCentavos() * i.quantidade()).sum();
    }

    private static String resumir(Compra c) {
        try {
            byte[] conteudo = (c.email() + "\n" + c.totalCentavos() + "\n" + c.cenario() + "\n" + c.uf()).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
