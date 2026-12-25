package porcia.pagamento;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;

/**
 * Regra do pagamento falso, usada pelo serviço de pagamento e, na loja pública, dentro de pedidos. Há no máximo uma cobrança por pedido, e a primeira
 * decisão gravada vale para sempre: cobrar de novo devolve a mesma resposta, e cancelar antes impede uma cobrança atrasada de passar.
 */
@ApplicationScoped
public class Cobrancas {

    private record Gravada(Situacao situacao, long valor) {
    }

    private final Banco banco;
    private final Duration atraso;

    Cobrancas(Banco banco, @ConfigProperty(name = "porcia.pagamento.atraso", defaultValue = "3S") Duration atraso) {
        this.banco = banco;
        this.atraso = atraso;
    }

    public Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario) {
        boolean nova = gravar(pedido, valorCentavos, cenario == Cenario.RECUSAR ? Situacao.RECUSADA : Situacao.APROVADA);
        if (nova && cenario == Cenario.DEMORAR) {
            demorar();
        }
        Gravada g = ler(pedido);
        if (g.situacao() != Situacao.CANCELADA && g.valor() != valorCentavos) {
            throw new ErroNegocio(MotivoDaRecusa.CONFLITO, "VALOR_DIFERENTE", "Este pedido já foi cobrado com outro valor");
        }
        return g.situacao();
    }

    /** Se já foi aprovada ou recusada, nada muda e a resposta conta qual foi. */
    public Situacao cancelar(UUID pedido) {
        gravar(pedido, 0, Situacao.CANCELADA);
        return ler(pedido).situacao();
    }

    private boolean gravar(UUID pedido, long valor, Situacao situacao) {
        return banco.executar("insert into cobranca (pedido_id, valor_centavos, situacao) values (?, ?, ?) on conflict (pedido_id) do nothing",
                pedido, valor, situacao.name()) == 1;
    }

    private Gravada ler(UUID pedido) {
        return banco.buscar("select situacao, valor_centavos from cobranca where pedido_id = ?",
                r -> new Gravada(Situacao.valueOf(r.getString(1)), r.getLong(2)), pedido).orElseThrow();
    }

    private void demorar() {
        try {
            Thread.sleep(atraso);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("resposta interrompida", e);
        }
    }
}
