package porcia.pedidos;

import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;

/** Único lugar que escreve em {@code estoque}. Todo comando percorre os produtos na ordem do id, por isso dois pedidos nunca se travam. */
@ApplicationScoped
public class Estoque {

    private static final int ULTIMAS_UNIDADES = 10;

    enum Faixa { DISPONIVEL, ULTIMAS_UNIDADES, ESGOTADO }

    record Linha(long produtoId, int inicial, int disponivel, int reservado, int vendido) {
    }

    record Conferencia(long produtoId, int inicial, int disponivel, int reservado, int vendido, long reservadoNosPedidos, long vendidoNosPedidos,
                       boolean certo) {
    }

    private final Banco banco;

    Estoque(Banco banco) {
        this.banco = banco;
    }

    /** O banco confere e baixa num comando só: não há instante entre ler e gravar. Devolve falso se não houver o bastante. */
    public boolean reservar(long produto, int quantidade) {
        return banco.executar("update estoque set disponivel = disponivel - ?, reservado = reservado + ? where produto_id = ? and disponivel >= ?",
                quantidade, quantidade, produto, quantidade) == 1;
    }

    void vender(UUID pedido) {
        mover(pedido, "vendido = vendido + ?");
    }

    void devolver(UUID pedido) {
        mover(pedido, "disponivel = disponivel + ?");
    }

    private void mover(UUID pedido, String destino) {
        record Parte(long produto, int quantidade) {
        }
        List<Parte> partes = banco.listar("select produto_id, quantidade from pedido_item where pedido_id = ? order by produto_id",
                r -> new Parte(r.getLong(1), r.getInt(2)), pedido);
        for (Parte p : partes) {
            banco.executar("update estoque set reservado = reservado - ?, " + destino + " where produto_id = ?", p.quantidade(), p.quantidade(), p.produto());
        }
    }

    /** Define o total que já entrou na loja. Repetir o comando não muda nada; menos do que já saiu é recusado. */
    Linha definirInicial(long produto, int inicial) {
        return banco.buscar("""
                insert into estoque as e (produto_id, inicial, disponivel) values (?, ?, ?)
                on conflict (produto_id) do update
                   set inicial = excluded.inicial, disponivel = excluded.inicial - e.reservado - e.vendido
                 where excluded.inicial >= e.reservado + e.vendido
                returning produto_id, inicial, disponivel, reservado, vendido""",
                r -> new Linha(r.getLong(1), r.getInt(2), r.getInt(3), r.getInt(4), r.getInt(5)), produto, inicial, inicial)
                .orElseThrow(() -> new ErroNegocio(MotivoDaRecusa.CONFLITO, "ESTOQUE_JA_SAIU", "Já foram reservadas ou vendidas mais unidades do que isso"));
    }

    /** Um segundo de cache: a página consulta muito e a palavra final é sempre a da reserva. */
    @CacheResult(cacheName = "disponibilidade")
    Map<Long, Faixa> faixas(List<Long> produtos) {
        return banco.listar("select produto_id, disponivel from estoque where produto_id = any (?)",
                r -> Map.entry(r.getLong(1), faixa(r.getInt(2))), (Object) produtos.stream().mapToLong(Long::longValue).toArray())
                .stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private static Faixa faixa(int disponivel) {
        if (disponivel == 0) {
            return Faixa.ESGOTADO;
        }
        return disponivel <= ULTIMAS_UNIDADES ? Faixa.ULTIMAS_UNIDADES : Faixa.DISPONIVEL;
    }

    List<Conferencia> conferir() {
        return banco.listar("""
                select produto_id, inicial, disponivel, reservado, vendido, reservado_nos_pedidos, vendido_nos_pedidos, certo
                  from conferencia order by produto_id""",
                r -> new Conferencia(r.getLong(1), r.getInt(2), r.getInt(3), r.getInt(4), r.getInt(5), r.getLong(6), r.getLong(7), r.getBoolean(8)));
    }
}
