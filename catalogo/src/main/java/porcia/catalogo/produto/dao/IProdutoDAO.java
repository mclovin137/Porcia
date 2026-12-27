package porcia.catalogo.produto.dao;

import java.util.List;
import java.util.Optional;
import porcia.catalogo.produto.dominio.DadosDoProduto;
import porcia.catalogo.produto.dominio.Produto;

public interface IProdutoDAO {

    /** {@code padrao} já vem com os curingas digitados neutralizados. */
    List<Produto> listarAtivos(String padrao, int pular, int limite);

    Optional<Produto> buscarAtivo(long id);

    Produto criar(DadosDoProduto d);

    Produto alterar(long id, DadosDoProduto d);

    /** A foto não interessa a pedidos: não muda a versão. */
    void trocarFoto(long id, String chave);

    boolean existe(long id);
}
