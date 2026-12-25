package porcia.pedidos.estoque.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import porcia.comum.Banco;
import porcia.pedidos.estoque.dominio.ConferenciaDoEstoque;
import porcia.pedidos.estoque.dominio.SaldoDoEstoque;

/** Único lugar que escreve em {@code estoque}. Todo comando percorre os produtos na ordem do id, por isso dois pedidos nunca se travam. */
@ApplicationScoped
public class EstoqueDAO {

    private final Banco banco;

    EstoqueDAO(Banco banco) {
        this.banco = banco;
    }

    /** O banco confere e baixa num comando só: não há instante entre ler e gravar. Devolve falso se não houver o bastante. */
    public boolean reservar(long produto, int quantidade) {
        return banco.executar("update estoque set disponivel = disponivel - ?, reservado = reservado + ? where produto_id = ? and disponivel >= ?",
                quantidade, quantidade, produto, quantidade) == 1;
    }

    public void vender(UUID pedido) {
        mover(pedido, "vendido = vendido + ?");
    }

    public void devolver(UUID pedido) {
        mover(pedido, "disponivel = disponivel + ?");
    }

    /** {@code destino} é sempre um dos dois textos fixos acima. */
    private void mover(UUID pedido, String destino) {
        record Parte(long produto, int quantidade) {
        }
        List<Parte> partes = banco.listar("select produto_id, quantidade from pedido_item where pedido_id = ? order by produto_id",
                r -> new Parte(r.getLong(1), r.getInt(2)), pedido);
        for (Parte p : partes) {
            banco.executar("update estoque set reservado = reservado - ?, " + destino + " where produto_id = ?", p.quantidade(), p.quantidade(), p.produto());
        }
    }

    /** Vazio se já foram reservadas ou vendidas mais unidades do que {@code inicial}. Repetir o comando não muda nada. */
    public Optional<SaldoDoEstoque> definirInicial(long produto, int inicial) {
        return banco.buscar("""
                insert into estoque as e (produto_id, inicial, disponivel) values (?, ?, ?)
                on conflict (produto_id) do update
                   set inicial = excluded.inicial, disponivel = excluded.inicial - e.reservado - e.vendido
                 where excluded.inicial >= e.reservado + e.vendido
                returning produto_id, inicial, disponivel, reservado, vendido""", EstoqueDAO::lerSaldo, produto, inicial, inicial);
    }

    public Map<Long, Integer> disponiveis(List<Long> produtos) {
        return banco.listar("select produto_id, disponivel from estoque where produto_id = any (?)", r -> Map.entry(r.getLong(1), r.getInt(2)),
                (Object) produtos.stream().mapToLong(Long::longValue).toArray()).stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public List<ConferenciaDoEstoque> conferir() {
        return banco.listar("""
                select produto_id, inicial, disponivel, reservado, vendido, reservado_nos_pedidos, vendido_nos_pedidos, certo
                  from conferencia order by produto_id""",
                r -> new ConferenciaDoEstoque(lerSaldo(r), r.getLong(6), r.getLong(7), r.getBoolean(8)));
    }

    private static SaldoDoEstoque lerSaldo(ResultSet r) throws SQLException {
        return new SaldoDoEstoque(r.getLong(1), r.getInt(2), r.getInt(3), r.getInt(4), r.getInt(5));
    }
}
