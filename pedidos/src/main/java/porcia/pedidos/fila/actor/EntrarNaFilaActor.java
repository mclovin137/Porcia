package porcia.pedidos.fila.actor;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.carrinho.dao.ICarrinhoDAO;
import porcia.pedidos.fila.dominio.Lugar;
import porcia.pedidos.fila.dto.LugarDTO;

/** Só entra quem tem o que comprar: sem isso, qualquer um encheria a fila com sessões vazias. */
@ApplicationScoped
public class EntrarNaFilaActor {

    private final ConsultarLugarActor consultar;
    private final ICarrinhoDAO carrinhos;

    EntrarNaFilaActor(ConsultarLugarActor consultar, ICarrinhoDAO carrinhos) {
        this.consultar = consultar;
        this.carrinhos = carrinhos;
    }

    public LugarDTO executar(String sessao) {
        if (carrinhos.ler(sessao).isEmpty()) {
            throw new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "CARRINHO_VAZIO", "O carrinho está vazio ou venceu");
        }
        Lugar l = consultar.executar(sessao);
        return new LugarDTO(l.liberado(), l.posicao(), l.esperaSegundos());
    }
}
