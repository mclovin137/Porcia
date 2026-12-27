package porcia.catalogo.produto.actor;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.catalogo.foto.dominio.Imagem;
import porcia.catalogo.foto.integracao.IArmazemDeFotos;
import porcia.catalogo.produto.dao.IProdutoDAO;
import porcia.comum.ErroNegocio;
import porcia.comum.registro.dao.IRegistroDAO;
import porcia.comum.registro.dominio.Autor;
import porcia.comum.registro.dominio.Registro;

/** A foto não interessa a pedidos: não gera evento. */
@ApplicationScoped
public class TrocarFotoActor {

    private final IProdutoDAO produtos;
    private final IRegistroDAO registros;
    private final IArmazemDeFotos fotos;
    private final ListarVitrineActor vitrine;

    TrocarFotoActor(IProdutoDAO produtos, IRegistroDAO registros, IArmazemDeFotos fotos, ListarVitrineActor vitrine) {
        this.produtos = produtos;
        this.registros = registros;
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
        QuarkusTransaction.requiringNew().run(() -> {
            produtos.trocarFoto(id, chave);
            registros.incluir(new Registro(Autor.ADMINISTRACAO, "FOTO_TROCADA", "produto " + id, chave, UUID.randomUUID()));
        });
        vitrine.esquecer();
    }
}
