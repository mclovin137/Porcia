package porcia.pedidos.pedido.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import porcia.comum.Banco;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pedidos.pedido.dominio.DadosDaCompra;
import porcia.pedidos.pedido.dominio.EstadoDoPedido;
import porcia.pedidos.pedido.dominio.NovoPedido;
import porcia.pedidos.pedido.dominio.Pedido;
import porcia.pedidos.pedido.dominio.PedidoEmAberto;
import porcia.pedidos.pedido.dominio.PedidoGravado;
import porcia.pedidos.pedido.dominio.UnidadesLevadas;
import porcia.pedidos.pedido.dominio.Visitante;

@ApplicationScoped
public class PedidoDAO {

    private static final String COLUNAS = "select id, estado, total_centavos, validade, criado_em, resumo, frete_centavos, "
            + "(select enviado_em from aviso where pedido_id = pedido.id) from pedido ";

    private final Banco banco;

    PedidoDAO(Banco banco) {
        this.banco = banco;
    }

    /**
     * Falso se a chave já tem pedido. Quando duas chamadas chegam juntas, a segunda espera aqui a primeira terminar: se ela gravou, devolve falso; se
     * desistiu (esgotado), a segunda segue.
     */
    public boolean criar(NovoPedido n) {
        DadosDaCompra compra = n.compra();
        return banco.executar("""
                insert into pedido (id, sessao, chave, resumo, estado, email, cenario, uf, frete_centavos, total_centavos, validade)
                values (?, ?, ?, ?, 'RESERVADO', ?, ?, ?, ?, ?, ?)
                on conflict on constraint pedido_unico_por_chave do nothing""", n.id(), n.sessao(), n.chave(), n.resumo(),
                compra.email(), compra.cenario() == null ? null : compra.cenario().name(), compra.uf(), n.freteCentavos(), n.totalCentavos(), n.validade()) == 1;
    }

    public void incluir(UUID pedido, Pedido.Item item) {
        banco.executar("insert into pedido_item (pedido_id, produto_id, nome, quantidade, preco_centavos) values (?, ?, ?, ?, ?)",
                pedido, item.produtoId(), item.nome(), item.quantidade(), item.precoCentavos());
    }

    /** Só muda se o estado ainda for um dos esperados. Entre uma confirmação e uma expiração simultâneas, uma das duas recebe falso. */
    public boolean mudar(UUID id, EstadoDoPedido para, EstadoDoPedido... de) {
        String esperados = String.join(",", List.of(de).stream().map(Enum::name).toList());
        return banco.executar("update pedido set estado = ?, alterado_em = now() where id = ? and estado = any (string_to_array(?, ','))",
                para.name(), id, esperados) == 1;
    }

    public void analisar(UUID id) {
        banco.executar("update pedido set estado = 'EM_ANALISE', alterado_em = now(), proxima_consulta = now() + interval '5 seconds' "
                + "where id = ? and estado = 'RESERVADO'", id);
    }

    /** Reserva o lote por 30 segundos para quem chamou. Outra réplica pula as mesmas linhas; se esta cair, a consulta seguinte as encontra de novo. */
    public List<PedidoEmAberto> assumirEmAberto(int limite) {
        return banco.listar("""
                update pedido set proxima_consulta = now() + interval '30 seconds'
                 where id in (select id from pedido where estado in ('RESERVADO', 'EM_ANALISE') and proxima_consulta <= now()
                               order by proxima_consulta limit ? for update skip locked)
                returning id, total_centavos, cenario, validade <= now()""",
                r -> new PedidoEmAberto(r.getObject(1, UUID.class), r.getLong(2), r.getString(3) == null ? null : Cenario.valueOf(r.getString(3)),
                        r.getBoolean(4)), limite);
    }

    public Optional<PedidoGravado> buscarPorChave(String sessao, String chave) {
        return banco.buscar(COLUNAS + "where sessao = ? and chave = ?", this::ler, sessao, chave).map(this::comItens);
    }

    /** Pedido de outra sessão é tratado como inexistente. */
    public Optional<Pedido> buscarDaSessao(UUID id, String sessao) {
        return banco.buscar(COLUNAS + "where id = ? and sessao = ?", this::ler, id, sessao).map(this::comItens).map(PedidoGravado::pedido);
    }

    /** Vale até o fim da transação. A vizinhança contém a rede, por isso uma trava basta. */
    public void travarVizinhanca(Visitante v) {
        banco.buscar("select 1 from pg_advisory_xact_lock(hashtextextended(?, 0))", r -> r.getInt(1), v.vizinhanca());
    }

    /** O que está com o visitante e com a vizinhança agora: o que voltou ao estoque não conta. */
    public UnidadesLevadas unidadesLevadas(Visitante v, Duration periodo) {
        return banco.buscar("""
                select coalesce(sum(i.quantidade) filter (where p.visitante = ?), 0), coalesce(sum(i.quantidade), 0)
                  from pedido p join pedido_item i on i.pedido_id = p.id
                 where p.vizinhanca = ? and p.criado_em > now() - make_interval(secs => ?)
                   and p.estado in ('RESERVADO', 'EM_ANALISE', 'CONFIRMADO')""", r -> new UnidadesLevadas(r.getLong(1), r.getLong(2)),
                v.marca(), v.vizinhanca(), (double) periodo.toSeconds()).orElseThrow();
    }

    public void marcar(UUID pedido, Visitante v) {
        banco.executar("update pedido set visitante = ?, vizinhanca = ? where id = ?", v.marca(), v.vizinhanca(), pedido);
    }

    public int esquecerVisitantes(Duration idade) {
        return banco.executar("update pedido set visitante = null, vizinhanca = null where vizinhanca is not null "
                + "and criado_em < now() - make_interval(secs => ?)", (double) idade.toSeconds());
    }

    /** O pedido continua inteiro para a conta do estoque; só deixa de apontar para uma pessoa. O resumo sai junto: com ele daria para confirmar um palpite. */
    public int esquecerEmails(Duration idade) {
        return banco.executar("""
                update pedido set email = '', resumo = ''
                 where email <> '' and estado in ('CONFIRMADO', 'RECUSADO', 'EXPIRADO') and alterado_em < now() - make_interval(secs => ?)
                   and (estado <> 'CONFIRMADO' or exists (select 1 from aviso where pedido_id = pedido.id and enviado_em is not null))""",
                (double) idade.toSeconds());
    }

    private PedidoGravado ler(ResultSet r) throws SQLException {
        return new PedidoGravado(new Pedido(r.getObject(1, UUID.class), EstadoDoPedido.valueOf(r.getString(2)), List.of(), r.getLong(7), r.getLong(3),
                r.getObject(4, OffsetDateTime.class).toInstant(), r.getObject(5, OffsetDateTime.class).toInstant(),
                r.getObject(8) == null ? null : r.getObject(8, OffsetDateTime.class).toInstant()), r.getString(6));
    }

    private PedidoGravado comItens(PedidoGravado g) {
        Pedido p = g.pedido();
        List<Pedido.Item> itens = banco.listar("select produto_id, nome, quantidade, preco_centavos from pedido_item where pedido_id = ? order by produto_id",
                r -> new Pedido.Item(r.getLong(1), r.getString(2), r.getInt(3), r.getInt(4)), p.id());
        return new PedidoGravado(new Pedido(p.id(), p.estado(), itens, p.freteCentavos(), p.totalCentavos(), p.validade(), p.criadoEm(),
                p.avisadoEm()), g.resumo());
    }
}
