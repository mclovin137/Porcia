package porcia.pedidos.frete.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.Optional;
import porcia.comum.Banco;
import porcia.pedidos.frete.dominio.Frete;

/** A última cotação que cada sessão viu. */
@ApplicationScoped
public class FreteDAO implements IFreteDAO {

    private final Banco banco;

    FreteDAO(Banco banco) {
        this.banco = banco;
    }

    @Override
    public Optional<Frete> buscarValida(String sessao, String uf, String carrinho) {
        return banco.buscar("select centavos, prazo_dias, transportadora from frete_cotado where sessao = ? and uf = ? and carrinho = ? and vence_em > now()",
                r -> new Frete(r.getLong(1), r.getInt(2), r.getString(3)), sessao, uf, carrinho);
    }

    @Override
    public void guardar(String sessao, String uf, String carrinho, Frete f, Duration validade) {
        banco.executar("""
                insert into frete_cotado (sessao, uf, carrinho, centavos, prazo_dias, transportadora, vence_em)
                values (?, ?, ?, ?, ?, ?, now() + make_interval(secs => ?))
                on conflict (sessao) do update
                   set uf = excluded.uf, carrinho = excluded.carrinho, centavos = excluded.centavos, prazo_dias = excluded.prazo_dias,
                       transportadora = excluded.transportadora, vence_em = excluded.vence_em""",
                sessao, uf, carrinho, f.centavos(), f.prazoDias(), f.transportadora(), (double) validade.toSeconds());
    }

    @Override
    public void apagarVencidos() {
        banco.executar("delete from frete_cotado where vence_em < now()");
    }
}
