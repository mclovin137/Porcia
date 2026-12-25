package porcia.comum.evento.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.UUID;
import porcia.comum.Banco;
import porcia.comum.evento.dto.Evento;

/** Eventos gravados na mesma transação da mudança que os causou. */
@ApplicationScoped
public class OutboxDAO {

    private final Banco banco;

    OutboxDAO(Banco banco) {
        this.banco = banco;
    }

    /** Chamar dentro da transação que faz a mudança. */
    public void gravar(Evento evento) {
        banco.executar("insert into outbox (id, tipo, corpo) values (?, ?, ?)", evento.id(), evento.tipo(), evento.corpo());
    }

    /** Trava as linhas até o fim da transação. Outra réplica pula estas e pega as seguintes. */
    public List<Evento> travarPendentes(int limite) {
        return banco.listar("select id, tipo, corpo from outbox where enviado_em is null order by sequencia limit ? for update skip locked",
                r -> new Evento(r.getObject(1, UUID.class), r.getString(2), r.getString(3)), limite);
    }

    public void marcarEnviados(List<Evento> eventos) {
        banco.executar("update outbox set enviado_em = now() where id = any (?)", (Object) eventos.stream().map(Evento::id).toArray(UUID[]::new));
    }

    public int apagarAntigos() {
        return banco.executar("delete from outbox where enviado_em < now() - interval '7 days'");
    }
}
