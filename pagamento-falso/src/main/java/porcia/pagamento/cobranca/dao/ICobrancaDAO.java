package porcia.pagamento.cobranca.dao;

import java.util.UUID;
import porcia.pagamento.cobranca.dominio.Cobranca;

public interface ICobrancaDAO {

    /** Falso se o pedido já tinha uma decisão. */
    boolean gravarSeNova(UUID pedido, Cobranca cobranca);

    Cobranca ler(UUID pedido);
}
