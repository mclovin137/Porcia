package porcia.pedidos;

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
import org.jboss.logging.Logger;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.frete.actor.CotarFreteActor;

/** Transforma o carrinho em pedido, uma vez por chave de idempotência: primeiro reserva o estoque, depois cobra. */
@ApplicationScoped
class Checkout {

    private static final Logger REGISTRO = Logger.getLogger(Checkout.class);

    /** {@code novo} é falso quando a chave já tinha um pedido. */
    record Resultado(Pedido pedido, boolean novo) {
    }

    private final Carrinhos carrinhos;
    private final CopiaDoCatalogo catalogo;
    private final Estoque estoque;
    private final Pedidos pedidos;
    private final Caixa caixa;
    private final Fila fila;
    private final CotarFreteActor cotarFrete;
    private final Duration validade;

    Checkout(Carrinhos carrinhos, CopiaDoCatalogo catalogo, Estoque estoque, Pedidos pedidos, Caixa caixa, Fila fila, CotarFreteActor cotarFrete,
             @ConfigProperty(name = "porcia.reserva.validade") Duration validade) {
        this.carrinhos = carrinhos;
        this.catalogo = catalogo;
        this.estoque = estoque;
        this.pedidos = pedidos;
        this.caixa = caixa;
        this.fila = fila;
        this.cotarFrete = cotarFrete;
        this.validade = validade;
    }

    Resultado comprar(String sessao, String chave, Compra compra) {
        Resultado r = reservar(sessao, chave, compra);
        if (!r.novo()) {
            return r;
        }
        fila.usarVez(sessao);
        esvaziar(sessao, r.pedido().itens());
        caixa.cobrar(new Pedidos.EmAberto(r.pedido().id(), r.pedido().totalCentavos(), compra.cenario(), false));
        return new Resultado(pedidos.daSessao(r.pedido().id(), sessao).orElseThrow(), true);
    }

    Resultado reservar(String sessao, String chave, Compra compra) {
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
        fila.exigirVez(sessao);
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
        Map<Long, ProdutoCopia> produtos = catalogo.produtos(carrinho.stream().map(ItemCarrinho::produtoId).toList());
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

    /** O pedido já existe: se a limpeza falhar, sobra só um carrinho cheio, que não vale repetir a compra. */
    private void esvaziar(String sessao, List<Pedido.Item> itens) {
        try {
            carrinhos.remover(sessao, itens.stream().map(Pedido.Item::produtoId).toList());
        } catch (RuntimeException e) {
            REGISTRO.warnf("carrinho não esvaziado: %s", e.getMessage());
        }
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
