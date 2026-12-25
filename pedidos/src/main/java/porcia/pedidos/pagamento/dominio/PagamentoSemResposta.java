package porcia.pedidos.pagamento.dominio;

/** Não se sabe se a cobrança aconteceu. Nunca pode ser tratado como recusa. */
public class PagamentoSemResposta extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PagamentoSemResposta(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
