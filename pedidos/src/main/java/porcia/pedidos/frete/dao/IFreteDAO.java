package porcia.pedidos.frete.dao;

import java.time.Duration;
import java.util.Optional;
import porcia.pedidos.frete.dominio.Frete;

public interface IFreteDAO {

    Optional<Frete> buscarValida(String sessao, String uf, String carrinho);

    void guardar(String sessao, String uf, String carrinho, Frete f, Duration validade);

    void apagarVencidos();
}
