package porcia.pedidos.pedido.dao;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import porcia.pedidos.pedido.dominio.EstadoDoPedido;
import porcia.pedidos.pedido.dominio.NovoPedido;
import porcia.pedidos.pedido.dominio.Pedido;
import porcia.pedidos.pedido.dominio.PedidoEmAberto;
import porcia.pedidos.pedido.dominio.PedidoGravado;
import porcia.pedidos.pedido.dominio.UnidadesLevadas;
import porcia.pedidos.pedido.dominio.Visitante;

public interface IPedidoDAO {

    /**
     * Falso se a chave já tem pedido. Quando duas chamadas chegam juntas, a segunda espera aqui a primeira terminar: se ela gravou, devolve falso; se
     * desistiu (esgotado), a segunda segue.
     */
    boolean criar(NovoPedido n);

    void incluir(UUID pedido, Pedido.Item item);

    /** Só muda se o estado ainda for um dos esperados. Entre uma confirmação e uma expiração simultâneas, uma das duas recebe falso. */
    boolean mudar(UUID id, EstadoDoPedido para, EstadoDoPedido... de);

    /** Falso se o pedido já saiu de reservado. */
    boolean analisar(UUID id);

    /** Reserva o lote por 30 segundos para quem chamou. Outra réplica pula as mesmas linhas; se esta cair, a consulta seguinte as encontra de novo. */
    List<PedidoEmAberto> assumirEmAberto(int limite);

    Optional<PedidoGravado> buscarPorChave(String sessao, String chave);

    /** Pedido de outra sessão é tratado como inexistente. */
    Optional<Pedido> buscarDaSessao(UUID id, String sessao);

    /** Vale até o fim da transação. A vizinhança contém a rede, por isso uma trava basta. */
    void travarVizinhanca(Visitante v);

    /** O que está com o visitante e com a vizinhança agora: o que voltou ao estoque não conta. */
    UnidadesLevadas unidadesLevadas(Visitante v, Duration periodo);

    void marcar(UUID pedido, Visitante v);

    int esquecerVisitantes(Duration idade);

    /** O pedido continua inteiro para a conta do estoque; só deixa de apontar para uma pessoa. O resumo sai junto: com ele daria para confirmar um palpite. */
    int esquecerEmails(Duration idade);
}
