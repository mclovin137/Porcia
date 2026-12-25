package porcia.pedidos.frete.integracao;

import porcia.pedidos.frete.dominio.Carga;
import porcia.pedidos.frete.dominio.Frete;

/** De onde vem o preço do frete. Pode lançar qualquer exceção: quem chama usa a tabela de reserva. */
public interface ITransporte {

    Frete cotar(String uf, Carga carga);
}
