package porcia.comum;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.UUID;

/**
 * Eventos gravados na mesma transação da mudança que os causou. Uma rotina lê os pendentes e entrega "pelo menos uma vez":
 * se o processo cai depois de enviar e antes de marcar, o evento sai de novo com o mesmo id.
 */
@ApplicationScoped
public class Outbox {

    public static final int LOTE = 10;

    private final Banco banco;
    private final ObjectMapper json;
    private final MeterRegistry metricas;

    Outbox(Banco banco, ObjectMapper json, MeterRegistry metricas) {
        this.banco = banco;
        this.json = json;
        this.metricas = metricas;
    }

    /** Chamar dentro da transação que faz a mudança. */
    public UUID gravar(Object evento) {
        UUID id = UUID.randomUUID();
        try {
            banco.executar("insert into outbox (id, tipo, corpo) values (?, ?, ?)", id, evento.getClass().getSimpleName(), json.writeValueAsString(evento));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("evento não serializável", e);
        }
        return id;
    }

    /** Entrega tudo o que está pendente. Réplicas em paralelo pegam linhas diferentes. */
    public int publicarPendentes(Publicador destino) {
        int total = 0;
        int enviados;
        do {
            enviados = QuarkusTransaction.requiringNew().call(() -> publicarLote(destino));
            total += enviados;
        } while (enviados == LOTE);
        if (total > 0) {
            metricas.counter("porcia_eventos_publicados").increment(total);
        }
        return total;
    }

    private int publicarLote(Publicador destino) {
        List<Evento> lote = banco.listar(
                "select id, tipo, corpo from outbox where enviado_em is null order by sequencia limit " + LOTE + " for update skip locked",
                r -> new Evento(r.getObject(1, UUID.class), r.getString(2), r.getString(3)));
        if (!lote.isEmpty()) {
            destino.publicar(lote);
            banco.executar("update outbox set enviado_em = now() where id = any (?)", (Object) lote.stream().map(Evento::id).toArray(UUID[]::new));
        }
        return lote.size();
    }

    public int apagarAntigos() {
        return banco.executar("delete from outbox where enviado_em < now() - interval '7 days'");
    }
}
