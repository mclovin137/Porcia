package porcia.pedidos.pagamento.integracao;

import java.util.UUID;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pagamento.cobranca.dominio.Situacao;

/** Acesso ao pagamento. As duas operações podem ser repetidas à vontade para o mesmo pedido. */
public interface IPagamento {

    Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario);

    /** Impede uma cobrança futura. Se ela já aconteceu, devolve o que foi decidido. */
    Situacao cancelar(UUID pedido);
}
