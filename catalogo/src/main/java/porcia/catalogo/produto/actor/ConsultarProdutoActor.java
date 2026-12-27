package porcia.catalogo.produto.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.catalogo.foto.integracao.IArmazemDeFotos;
import porcia.catalogo.produto.builder.ProdutoBuilder;
import porcia.catalogo.produto.dao.IProdutoDAO;
import porcia.catalogo.produto.dto.ItemVitrineDTO;
import porcia.comum.ErroNegocio;

@ApplicationScoped
public class ConsultarProdutoActor {

    private final IProdutoDAO produtos;
    private final IArmazemDeFotos fotos;
    private final ProdutoBuilder builder;

    ConsultarProdutoActor(IProdutoDAO produtos, IArmazemDeFotos fotos, ProdutoBuilder builder) {
        this.produtos = produtos;
        this.fotos = fotos;
        this.builder = builder;
    }

    public ItemVitrineDTO executar(long id) {
        return produtos.buscarAtivo(id).map(p -> builder.item(p, fotos.enderecoOuNulo(p.foto()))).orElseThrow(() -> ErroNegocio.naoEncontrado("Produto"));
    }
}
