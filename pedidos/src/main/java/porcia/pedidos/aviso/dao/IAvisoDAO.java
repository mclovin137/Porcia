package porcia.pedidos.aviso.dao;

import java.util.UUID;
import porcia.pedidos.aviso.dominio.DadosDoAviso;

public interface IAvisoDAO {

    /** Falso se outro processo tem a posse ou se o aviso já saiu. A posse vence em um minuto, para o caso de quem a tomou cair. */
    boolean assumir(UUID pedido);

    boolean enviado(UUID pedido);

    void marcarEnviado(UUID pedido);

    DadosDoAviso dados(UUID pedido);
}
