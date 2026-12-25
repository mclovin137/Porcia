package porcia.pedidos;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.Banco;
import porcia.comum.Outbox;
import porcia.comum.Publicador;

/** Tudo aqui pode rodar em várias réplicas ao mesmo tempo: cada linha tem um dono só por vez. */
@ApplicationScoped
class Rotinas {

    private final Caixa caixa;
    private final Outbox outbox;
    private final Publicador destino;
    private final Banco banco;

    Rotinas(Caixa caixa, Outbox outbox, Publicador destino, Banco banco) {
        this.caixa = caixa;
        this.outbox = outbox;
        this.destino = destino;
        this.banco = banco;
    }

    @Scheduled(every = "{porcia.reserva.intervalo}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void conciliar() {
        caixa.conciliar();
    }

    @Scheduled(every = "{porcia.eventos.intervalo}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void publicar() {
        outbox.publicarPendentes(destino);
    }

    @Scheduled(every = "6h", delayed = "5m")
    void limpar() {
        outbox.apagarAntigos();
        banco.executar("delete from carrinho_item where vence_em < now()");
        banco.executar("delete from frete_cotado where vence_em < now()");
        banco.executar("delete from fila where entrou_em < now() - interval '1 day'");
    }
}
