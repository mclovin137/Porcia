package porcia.catalogo.produto.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.jboss.resteasy.reactive.ResponseStatus;
import porcia.catalogo.produto.actor.AlterarProdutoActor;
import porcia.catalogo.produto.actor.CriarProdutoActor;
import porcia.catalogo.produto.actor.TrocarFotoActor;
import porcia.catalogo.produto.dto.CadastroProdutoDTO;
import porcia.catalogo.produto.dto.ProdutoDTO;
import porcia.comum.Administracao;

@Path("/api/v1/admin/produtos")
@Administracao
class AdministracaoProdutoREST {

    private final CriarProdutoActor criar;
    private final AlterarProdutoActor alterar;
    private final TrocarFotoActor trocarFoto;

    AdministracaoProdutoREST(CriarProdutoActor criar, AlterarProdutoActor alterar, TrocarFotoActor trocarFoto) {
        this.criar = criar;
        this.alterar = alterar;
        this.trocarFoto = trocarFoto;
    }

    @POST
    @ResponseStatus(201)
    @APIResponse(responseCode = "201", description = "Produto criado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProdutoDTO.class)))
    public ProdutoDTO criar(@Valid @NotNull CadastroProdutoDTO cadastro) {
        return criar.executar(cadastro);
    }

    @PUT
    @Path("/{id}")
    public ProdutoDTO alterar(@PathParam("id") long id, @Valid @NotNull CadastroProdutoDTO cadastro) {
        return alterar.executar(id, cadastro);
    }

    @PUT
    @Path("/{id}/foto")
    public void trocarFoto(@PathParam("id") long id, byte[] conteudo) {
        trocarFoto.executar(id, conteudo == null ? new byte[0] : conteudo);
    }
}
