package porcia.catalogo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import org.jboss.resteasy.reactive.ResponseStatus;
import porcia.catalogo.foto.dominio.Imagem;
import porcia.catalogo.foto.integracao.IArmazemDeFotos;
import porcia.comum.Administracao;
import porcia.comum.ErroNegocio;

@Path("/api/admin/produtos")
@Administracao
class AdministracaoApi {

    private final Produtos produtos;
    private final IArmazemDeFotos fotos;
    private final Vitrine vitrine;

    AdministracaoApi(Produtos produtos, IArmazemDeFotos fotos, Vitrine vitrine) {
        this.produtos = produtos;
        this.fotos = fotos;
        this.vitrine = vitrine;
    }

    @POST
    @ResponseStatus(201)
    public Produto criar(@Valid @NotNull Cadastro cadastro) {
        Produto criado = produtos.criar(cadastro);
        vitrine.esquecer();
        return criado;
    }

    @PUT
    @Path("/{id}")
    public Produto alterar(@PathParam("id") long id, @Valid @NotNull Cadastro cadastro) {
        Produto alterado = produtos.alterar(id, cadastro);
        vitrine.esquecer();
        return alterado;
    }

    @PUT
    @Path("/{id}/foto")
    public void trocarFoto(@PathParam("id") long id, byte[] conteudo) {
        Imagem imagem = Imagem.reconhecer(conteudo == null ? new byte[0] : conteudo);
        if (!produtos.existe(id)) {
            throw ErroNegocio.naoEncontrado("Produto");
        }
        String chave = imagem.chave(id, conteudo);
        fotos.guardar(chave, conteudo, imagem.tipo());
        produtos.trocarFoto(id, chave);
        vitrine.esquecer();
    }
}
