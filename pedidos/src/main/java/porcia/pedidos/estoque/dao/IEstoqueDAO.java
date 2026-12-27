package porcia.pedidos.estoque.dao;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import porcia.pedidos.estoque.dominio.ConferenciaDoEstoque;
import porcia.pedidos.estoque.dominio.SaldoDoEstoque;

public interface IEstoqueDAO {

    /** O banco confere e baixa num comando só: não há instante entre ler e gravar. Devolve falso se não houver o bastante. */
    boolean reservar(long produto, int quantidade);

    void vender(UUID pedido);

    void devolver(UUID pedido);

    /** Vazio se já foram reservadas ou vendidas mais unidades do que {@code inicial}. Repetir o comando não muda nada. */
    Optional<SaldoDoEstoque> definirInicial(long produto, int inicial);

    Map<Long, Integer> disponiveis(List<Long> produtos);

    /** Uma página da conferência, na ordem do id. {@code depoisDe} é o último id já visto; zero começa do início. */
    List<ConferenciaDoEstoque> conferir(long depoisDe, int limite);

    /** Verdadeiro se a conta fecha em todos os produtos, não só numa página. */
    boolean contaFecha();
}
