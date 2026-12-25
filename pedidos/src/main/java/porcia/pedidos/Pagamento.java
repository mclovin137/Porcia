package porcia.pedidos;

import java.util.UUID;
import porcia.pagamento.Cenario;
import porcia.pagamento.Situacao;

/** Acesso ao pagamento. As duas operações podem ser repetidas à vontade para o mesmo pedido. */
interface Pagamento {

    Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario);

    /** Impede uma cobrança futura. Se ela já aconteceu, devolve o que foi decidido. */
    Situacao cancelar(UUID pedido);

    /** Não se sabe se a cobrança aconteceu. Nunca pode ser tratado como recusa. */
    class SemResposta extends RuntimeException {
        private static final long serialVersionUID = 1L;

        SemResposta(String mensagem, Throwable causa) {
            super(mensagem, causa);
        }
    }
}
