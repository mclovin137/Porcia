package porcia.catalogo.produto.builder;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.catalogo.produto.dominio.DadosDoProduto;
import porcia.catalogo.produto.dominio.Produto;
import porcia.catalogo.produto.dto.CadastroProdutoDTO;
import porcia.catalogo.produto.dto.ItemVitrineDTO;
import porcia.catalogo.produto.dto.ProdutoDTO;
import porcia.catalogo.produto.helper.TextoHelper;
import porcia.comum.evento.dto.ProdutoAlterado;

/** Converte entre o que entra e sai do serviço e o domínio. */
@ApplicationScoped
public class ProdutoBuilder {

    public DadosDoProduto dados(CadastroProdutoDTO c) {
        String descricao = c.descricao() == null ? "" : c.descricao();
        return new DadosDoProduto(c.nome(), descricao, TextoHelper.normalizar(c.nome() + " " + descricao), c.precoCentavos(), c.pesoGramas(),
                c.volumeCm3(), c.ativo() == null || c.ativo());
    }

    public ProdutoDTO resposta(Produto p) {
        return new ProdutoDTO(p.id(), p.nome(), p.descricao(), p.precoCentavos(), p.pesoGramas(), p.volumeCm3(), p.foto(), p.ativo(), p.versao());
    }

    public ProdutoAlterado evento(Produto p) {
        return new ProdutoAlterado(p.id(), p.versao(), p.nome(), p.precoCentavos(), p.pesoGramas(), p.volumeCm3(), p.ativo());
    }

    public ItemVitrineDTO item(Produto p, String enderecoDaFoto) {
        return new ItemVitrineDTO(p.id(), p.nome(), p.descricao(), p.precoCentavos(), enderecoDaFoto);
    }
}
