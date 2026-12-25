package porcia.pedidos.produto.builder;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.evento.dto.ProdutoAlterado;
import porcia.pedidos.produto.dominio.ProdutoCopia;

@ApplicationScoped
public class ProdutoCopiaBuilder {

    public ProdutoCopia montar(ProdutoAlterado e) {
        return new ProdutoCopia(e.produtoId(), e.versao(), e.nome(), e.precoCentavos(), e.pesoGramas(), e.volumeCm3(), e.ativo());
    }
}
