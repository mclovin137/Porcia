package porcia.catalogo.produto.actor;

import io.quarkus.cache.CacheInvalidateAll;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import porcia.catalogo.foto.integracao.IArmazemDeFotos;
import porcia.catalogo.produto.builder.ProdutoBuilder;
import porcia.catalogo.produto.dao.IProdutoDAO;
import porcia.catalogo.produto.dominio.Produto;
import porcia.catalogo.produto.dto.ItemVitrineDTO;
import porcia.catalogo.produto.dto.PaginaVitrineDTO;
import porcia.catalogo.produto.helper.TextoHelper;
import porcia.catalogo.produto.service.VitrineService;

/**
 * Páginas da loja prontas para enviar, com o endereço das fotos já assinado.
 *
 * <p>Cache {@code vitrine}: o dono é esta classe; a chave é o termo normalizado e a página; vence em {@code porcia.vitrine.cache}; criar, alterar ou
 * trocar a foto de um produto o esvazia depois do commit. O preço mostrado aqui não decide nada: o checkout confere o total.
 */
@ApplicationScoped
public class ListarVitrineActor {

    private final IProdutoDAO produtos;
    private final IArmazemDeFotos fotos;
    private final VitrineService vitrine;
    private final ProdutoBuilder builder;

    ListarVitrineActor(IProdutoDAO produtos, IArmazemDeFotos fotos, VitrineService vitrine, ProdutoBuilder builder) {
        this.produtos = produtos;
        this.fotos = fotos;
        this.vitrine = vitrine;
        this.builder = builder;
    }

    /** O termo chega normalizado para que "Açúcar" e "acucar" usem a mesma página guardada. */
    @CacheResult(cacheName = "vitrine")
    public PaginaVitrineDTO executar(String termoNormalizado, int pagina) {
        List<Produto> achados = produtos.listarAtivos(TextoHelper.paraLike(termoNormalizado), pagina * VitrineService.POR_PAGINA, vitrine.linhasAPedir());
        List<ItemVitrineDTO> itens = achados.stream().limit(VitrineService.POR_PAGINA).map(p -> builder.item(p, fotos.enderecoOuNulo(p.foto()))).toList();
        return new PaginaVitrineDTO(itens, pagina, vitrine.temMais(achados.size()));
    }

    /** Vale para esta réplica; as outras se atualizam quando o cache vence. */
    @CacheInvalidateAll(cacheName = "vitrine")
    public void esquecer() {
        // o interceptador limpa o cache
    }
}
