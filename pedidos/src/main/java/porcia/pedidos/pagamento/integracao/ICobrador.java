package porcia.pedidos.pagamento.integracao;

import java.util.UUID;
import porcia.pagamento.cobranca.dominio.Cenario;
import porcia.pagamento.cobranca.dominio.Situacao;

/** Cobrança enquanto a pessoa espera. Falha com exceção quando o pagamento não responde com clareza a tempo. */
public interface ICobrador {

    Situacao cobrar(UUID pedido, long valorCentavos, Cenario cenario);
}
