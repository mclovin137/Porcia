package porcia.pedidos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.frete.service.FreteService;
import porcia.pedidos.produto.dao.ProdutoCopiaDAO;
import porcia.pedidos.produto.dominio.ProdutoCopia;
import porcia.pedidos.sessao.rest.ComSessao;
import porcia.pedidos.sessao.rest.Sessao;

@Path("/api/carrinho")
@ComSessao
class CarrinhoApi {

    static final int PRODUTOS_DIFERENTES = 20;

    record Quantidade(@Min(1) @Max(10) int quantidade) {
    }

    /** {@code precoAnterior} só vem quando o preço mudou desde que o produto entrou no carrinho. */
    record Linha(long produtoId, String nome, int quantidade, int precoCentavos, Integer precoAnterior, boolean aVenda) {
    }

    /** {@code totalCentavos} é sem frete. */
    record Carrinho(List<Linha> itens, long totalCentavos, boolean pedeFrete) {
    }

    private final Sessao sessao;
    private final Carrinhos carrinhos;
    private final ProdutoCopiaDAO catalogo;
    private final FreteService frete;

    CarrinhoApi(Sessao sessao, Carrinhos carrinhos, ProdutoCopiaDAO catalogo, FreteService frete) {
        this.sessao = sessao;
        this.carrinhos = carrinhos;
        this.catalogo = catalogo;
        this.frete = frete;
    }

    @GET
    public Carrinho ver() {
        return mostrar(carrinhos.ler(sessao.id()));
    }

    private Carrinho mostrar(List<ItemCarrinho> itens) {
        Map<Long, ProdutoCopia> produtos = catalogo.buscar(itens.stream().map(ItemCarrinho::produtoId).toList());
        List<Linha> linhas = new ArrayList<>();
        long total = 0;
        for (ItemCarrinho item : itens) {
            ProdutoCopia p = produtos.get(item.produtoId());
            if (p == null) {
                continue;
            }
            linhas.add(new Linha(p.id(), p.nome(), item.quantidade(), p.precoCentavos(),
                    p.precoCentavos() == item.precoCentavos() ? null : item.precoCentavos(), p.ativo()));
            total += p.ativo() ? (long) p.precoCentavos() * item.quantidade() : 0;
        }
        return new Carrinho(linhas, total, frete.ligado());
    }

    @PUT
    @Path("/itens/{produto}")
    public Carrinho definir(@PathParam("produto") long produto, @Valid @NotNull Quantidade q) {
        ProdutoCopia p = catalogo.buscar(List.of(produto)).get(produto);
        if (p == null || !p.ativo()) {
            throw ErroNegocio.naoEncontrado("Produto");
        }
        List<ItemCarrinho> atuais = carrinhos.ler(sessao.id());
        if (atuais.size() >= PRODUTOS_DIFERENTES && atuais.stream().noneMatch(i -> i.produtoId() == produto)) {
            throw new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "CARRINHO_CHEIO", "O carrinho aceita até " + PRODUTOS_DIFERENTES + " produtos diferentes");
        }
        ItemCarrinho novo = new ItemCarrinho(produto, q.quantidade(), p.precoCentavos());
        carrinhos.gravar(sessao.id(), novo);
        return mostrar(Stream.concat(atuais.stream().filter(i -> i.produtoId() != produto), Stream.of(novo))
                .sorted(Comparator.comparingLong(ItemCarrinho::produtoId)).toList());
    }

    @DELETE
    @Path("/itens/{produto}")
    public Carrinho remover(@PathParam("produto") long produto) {
        carrinhos.remover(sessao.id(), List.of(produto));
        return ver();
    }
}
