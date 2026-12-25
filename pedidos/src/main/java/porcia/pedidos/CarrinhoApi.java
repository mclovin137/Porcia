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
import java.util.List;
import java.util.Map;
import porcia.comum.ErroNegocio;

@Path("/api/carrinho")
@ComSessao
class CarrinhoApi {

    static final int PRODUTOS_DIFERENTES = 20;

    record Quantidade(@Min(1) @Max(10) int quantidade) {
    }

    /** {@code precoAnterior} só vem quando o preço mudou desde que o produto entrou no carrinho. */
    record Linha(long produtoId, String nome, int quantidade, int precoCentavos, Integer precoAnterior, boolean aVenda) {
    }

    record Carrinho(List<Linha> itens, long totalCentavos) {
    }

    private final Sessao sessao;
    private final Carrinhos carrinhos;
    private final CopiaDoCatalogo catalogo;

    CarrinhoApi(Sessao sessao, Carrinhos carrinhos, CopiaDoCatalogo catalogo) {
        this.sessao = sessao;
        this.carrinhos = carrinhos;
        this.catalogo = catalogo;
    }

    @GET
    public Carrinho ver() {
        List<ItemCarrinho> itens = carrinhos.ler(sessao.id());
        Map<Long, ProdutoCopia> produtos = catalogo.produtos(itens.stream().map(ItemCarrinho::produtoId).toList());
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
        return new Carrinho(linhas, total);
    }

    @PUT
    @Path("/itens/{produto}")
    public Carrinho definir(@PathParam("produto") long produto, @Valid @NotNull Quantidade q) {
        ProdutoCopia p = catalogo.produtos(List.of(produto)).get(produto);
        if (p == null || !p.ativo()) {
            throw ErroNegocio.naoEncontrado("Produto");
        }
        List<ItemCarrinho> atuais = carrinhos.ler(sessao.id());
        if (atuais.size() >= PRODUTOS_DIFERENTES && atuais.stream().noneMatch(i -> i.produtoId() == produto)) {
            throw new ErroNegocio(422, "CARRINHO_CHEIO", "O carrinho aceita até " + PRODUTOS_DIFERENTES + " produtos diferentes");
        }
        carrinhos.gravar(sessao.id(), new ItemCarrinho(produto, q.quantidade(), p.precoCentavos()));
        return ver();
    }

    @DELETE
    @Path("/itens/{produto}")
    public Carrinho remover(@PathParam("produto") long produto) {
        carrinhos.remover(sessao.id(), List.of(produto));
        return ver();
    }
}
