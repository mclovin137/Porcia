package porcia.pedidos.fila.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.OptionalLong;
import porcia.comum.Banco;

/** O número sai de uma sequência e a vez avança com o relógio do banco, então qualquer réplica responde. */
@ApplicationScoped
public class FilaDAO {

    private final Banco banco;

    FilaDAO(Banco banco) {
        this.banco = banco;
    }

    /** Quem já está na fila mantém o número. Quem deixou o passe vencer volta para o fim. */
    public void entrar(String sessao) {
        banco.executar("delete from fila where sessao = ? and passe_ate < now()", sessao);
        banco.executar("insert into fila (sessao) values (?) on conflict do nothing", sessao);
    }

    /** No máximo uma vez por segundo entre todas as réplicas. Tempo parado não acumula vaga além do ritmo de um segundo. */
    public void avancar(int porSegundo) {
        banco.executar("""
                update fila_ritmo
                   set liberados = greatest(liberados, least(liberados + floor(extract(epoch from now() - medido_em) * ?)::bigint,
                                                            (select last_value from fila_numero) + ?)),
                       medido_em = now()
                 where medido_em <= now() - interval '1 second'""", porSegundo, porSegundo);
    }

    public void darPasseSeForAVez(String sessao, Duration passe) {
        banco.executar("update fila set passe_ate = now() + make_interval(secs => ?) "
                + "where sessao = ? and passe_ate is null and numero <= (select liberados from fila_ritmo)", (double) passe.toSeconds(), sessao);
    }

    /** Vazio para quem tem passe ou não está na fila. */
    public OptionalLong posicao(String sessao) {
        return banco.buscar("select numero - (select liberados from fila_ritmo) from fila where sessao = ? and passe_ate is null", r -> r.getLong(1), sessao)
                .map(OptionalLong::of).orElse(OptionalLong.empty());
    }

    /** Falso se não há passe valendo. Entre chamadas simultâneas com o mesmo passe, só uma recebe verdadeiro. */
    public boolean gastarPasse(String sessao) {
        return banco.executar("delete from fila where sessao = ? and passe_ate >= now()", sessao) == 1;
    }

    public void apagarAntigos() {
        banco.executar("delete from fila where entrou_em < now() - interval '1 day'");
    }
}
