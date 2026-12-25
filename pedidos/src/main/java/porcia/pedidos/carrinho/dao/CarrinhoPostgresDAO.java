package porcia.pedidos.carrinho.dao;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import porcia.comum.Banco;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;

public class CarrinhoPostgresDAO implements ICarrinhoDAO {

    private final Banco banco;
    private final Duration validade;
    private final Clock relogio;

    public CarrinhoPostgresDAO(Banco banco, Duration validade, Clock relogio) {
        this.banco = banco;
        this.validade = validade;
        this.relogio = relogio;
    }

    @Override
    public List<ItemCarrinho> ler(String sessao) {
        return banco.listar("select produto, quantidade, preco_centavos from carrinho_item where sessao = ? and vence_em > ? order by produto",
                r -> new ItemCarrinho(r.getLong(1), r.getInt(2), r.getInt(3)), sessao, agora());
    }

    @Override
    public void gravar(String sessao, ItemCarrinho item) {
        banco.executar("""
                insert into carrinho_item (sessao, produto, quantidade, preco_centavos, vence_em) values (?, ?, ?, ?, ?)
                on conflict (sessao, produto) do update
                   set quantidade = excluded.quantidade, preco_centavos = excluded.preco_centavos, vence_em = excluded.vence_em""",
                sessao, item.produtoId(), item.quantidade(), item.precoCentavos(), agora().plus(validade));
    }

    @Override
    public void remover(String sessao, Collection<Long> produtos) {
        for (Long produto : produtos) {
            banco.executar("delete from carrinho_item where sessao = ? and produto = ?", sessao, produto);
        }
    }

    private OffsetDateTime agora() {
        return OffsetDateTime.now(relogio);
    }

    @Override
    public void apagarVencidos() {
        banco.executar("delete from carrinho_item where vence_em < ?", agora());
    }
}
