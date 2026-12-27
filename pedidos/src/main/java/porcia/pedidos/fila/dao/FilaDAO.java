package porcia.pedidos.fila.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.OptionalLong;
import porcia.comum.Banco;

/** O número sai de uma sequência e a vez avança com o relógio do banco, então qualquer réplica responde. */
@ApplicationScoped
public class FilaDAO implements IFilaDAO {

    private final Banco banco;

    FilaDAO(Banco banco) {
        this.banco = banco;
    }

    @Override
    public void entrar(String sessao) {
        banco.executar("delete from fila where sessao = ? and passe_ate < now()", sessao);
        banco.executar("insert into fila (sessao) values (?) on conflict do nothing", sessao);
    }

    @Override
    public void avancar(int porSegundo) {
        banco.executar("""
                update fila_ritmo
                   set liberados = greatest(liberados, least(liberados + floor(extract(epoch from now() - medido_em) * ?)::bigint,
                                                            (select last_value from fila_numero) + ?)),
                       medido_em = now()
                 where medido_em <= now() - interval '1 second'""", porSegundo, porSegundo);
    }

    @Override
    public void darPasseSeForAVez(String sessao, Duration passe) {
        banco.executar("update fila set passe_ate = now() + make_interval(secs => ?) "
                + "where sessao = ? and passe_ate is null and numero <= (select liberados from fila_ritmo)", (double) passe.toSeconds(), sessao);
    }

    @Override
    public OptionalLong posicao(String sessao) {
        return banco.buscar("select numero - (select liberados from fila_ritmo) from fila where sessao = ? and passe_ate is null", r -> r.getLong(1), sessao)
                .map(OptionalLong::of).orElse(OptionalLong.empty());
    }

    @Override
    public boolean gastarPasse(String sessao) {
        return banco.executar("delete from fila where sessao = ? and passe_ate >= now()", sessao) == 1;
    }

    @Override
    public void apagarAntigos() {
        banco.executar("delete from fila where entrou_em < now() - interval '1 day'");
    }
}
