package porcia.pedidos;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.Map;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;

/**
 * Fila de entrada: num pico, as compras chegam ao estoque no ritmo que ele aguenta, na ordem de chegada. O número sai de uma sequência e a vez avança
 * com o relógio, então não há rotina nem dono da fila, e qualquer réplica responde.
 */
@ApplicationScoped
public class Fila {

    record Lugar(boolean liberado, long posicao, long esperaSegundos) {
        static final Lugar LIVRE = new Lugar(true, 0, 0);
    }

    private final Banco banco;
    private final boolean ativa;
    private final int porSegundo;
    private final Duration passe;

    Fila(Banco banco, @ConfigProperty(name = "porcia.fila.ativa") boolean ativa, @ConfigProperty(name = "porcia.fila.por-segundo") int porSegundo,
         @ConfigProperty(name = "porcia.fila.passe") Duration passe) {
        this.banco = banco;
        this.ativa = ativa;
        this.porSegundo = porSegundo;
        this.passe = passe;
    }

    /** Entra na fila, ou informa o lugar de quem já está. Perguntar muitas vezes não muda a ordem. */
    Lugar lugar(String sessao) {
        if (!ativa) {
            return Lugar.LIVRE;
        }
        banco.executar("delete from fila where sessao = ? and passe_ate < now()", sessao);
        banco.executar("insert into fila (sessao) values (?) on conflict do nothing", sessao);
        avancar();
        banco.executar("update fila set passe_ate = now() + make_interval(secs => ?) "
                + "where sessao = ? and passe_ate is null and numero <= (select liberados from fila_ritmo)", (double) passe.toSeconds(), sessao);
        return banco.buscar("select passe_ate is not null, numero - (select liberados from fila_ritmo) from fila where sessao = ?",
                r -> r.getBoolean(1) ? Lugar.LIVRE : new Lugar(false, r.getLong(2), 1 + r.getLong(2) / porSegundo), sessao)
                .orElse(Lugar.LIVRE);
    }

    public void exigirVez(String sessao) {
        Lugar l = lugar(sessao);
        if (!l.liberado()) {
            throw new ErroNegocio(MotivoDaRecusa.MUITAS_CHAMADAS, "FILA", "Muita gente comprando agora. Você está na fila.",
                    Map.of("posicao", l.posicao(), "esperaSegundos", l.esperaSegundos()));
        }
    }

    /** Uma vez vale uma compra. */
    public void usarVez(String sessao) {
        if (ativa) {
            banco.executar("delete from fila where sessao = ?", sessao);
        }
    }

    /** No máximo uma vez por segundo entre todas as réplicas. Tempo parado não acumula vaga além do ritmo de um segundo. */
    private void avancar() {
        banco.executar("""
                update fila_ritmo
                   set liberados = greatest(liberados, least(liberados + floor(extract(epoch from now() - medido_em) * ?)::bigint,
                                                            (select last_value from fila_numero) + ?)),
                       medido_em = now()
                 where medido_em <= now() - interval '1 second'""", porSegundo, porSegundo);
    }
}
