package porcia.pedidos;

import java.util.UUID;
import porcia.pagamento.Cenario;
import porcia.pagamento.Cobrancas;
import porcia.pagamento.Situacao;

/** Na loja pública, um serviço de pagamento separado estaria dormindo e estouraria o prazo; por isso ele roda aqui dentro. */
class PagamentoEmbutido implements Pagamento {

    private final Cobrancas cobrancas;

    PagamentoEmbutido(Cobrancas cobrancas) {
        this.cobrancas = cobrancas;
    }

    @Override
    public Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario) {
        return cobrancas.cobrar(pedido, valorCentavos, cenario);
    }

    @Override
    public Situacao cancelar(UUID pedido) {
        return cobrancas.cancelar(pedido);
    }
}
