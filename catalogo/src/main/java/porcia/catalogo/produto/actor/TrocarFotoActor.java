package porcia.catalogo.produto.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.catalogo.foto.dominio.Imagem;
import porcia.catalogo.foto.integracao.IArmazemDeFotos;
import porcia.catalogo.produto.dao.IProdutoDAO;
import porcia.comum.ErroNegocio;

/** A foto não interessa a pedidos: não gera evento. */
@ApplicationScoped
public class TrocarFotoActor {

    private final IProdutoDAO produtos;
    private final IArmazemDeFotos fotos;
    private final ListarVitrineActor vitrine;

    TrocarFotoActor(IProdutoDAO produtos, IArmazemDeFotos fotos, ListarVitrineActor vitrine) {
        this.produtos = produtos;
        this.fotos = fotos;
        this.vitrine = vitrine;
    }

    public void executar(long id, byte[] conteudo) {
        Imagem imagem = Imagem.reconhecer(conteudo);
        if (!produtos.existe(id)) {
            throw ErroNegocio.naoEncontrado("Produto");
        }
        String chave = imagem.chave(id, conteudo);
        fotos.guardar(chave, conteudo, imagem.tipo());
        produtos.trocarFoto(id, chave);
        vitrine.esquecer();
    }
}
