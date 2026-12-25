package porcia.pedidos.pagamento.integracao;

import java.util.UUID;
import porcia.pagamento.cobranca.actor.CancelarCobrancaActor;
import porcia.pagamento.cobranca.actor.CobrarActor;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pagamento.cobranca.dominio.Situacao;

/** Na loja pública, um serviço de pagamento separado estaria dormindo e estouraria o prazo; por isso ele roda aqui dentro. */
public class PagamentoEmbutido implements IPagamento {

    private final CobrarActor cobrar;
    private final CancelarCobrancaActor cancelar;

    public PagamentoEmbutido(CobrarActor cobrar, CancelarCobrancaActor cancelar) {
        this.cobrar = cobrar;
        this.cancelar = cancelar;
    }

    @Override
    public Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario) {
        return cobrar.executar(pedido, valorCentavos, cenario);
    }

    @Override
    public Situacao cancelar(UUID pedido) {
        return cancelar.executar(pedido);
    }
}
