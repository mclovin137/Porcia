package porcia.pedidos.estoque.builder;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import porcia.pedidos.estoque.dominio.ConferenciaDoEstoque;
import porcia.pedidos.estoque.dominio.SaldoDoEstoque;
import porcia.pedidos.estoque.dto.ConferenciaDTO;
import porcia.pedidos.estoque.dto.SaldoDoEstoqueDTO;

@ApplicationScoped
public class EstoqueBuilder {

    public SaldoDoEstoqueDTO resposta(SaldoDoEstoque s) {
        return new SaldoDoEstoqueDTO(s.produtoId(), s.inicial(), s.disponivel(), s.reservado(), s.vendido());
    }

    public ConferenciaDTO resposta(List<ConferenciaDoEstoque> linhas) {
        return new ConferenciaDTO(linhas.stream().allMatch(ConferenciaDoEstoque::certo), linhas.stream().map(EstoqueBuilder::linha).toList());
    }

    private static ConferenciaDTO.Produto linha(ConferenciaDoEstoque c) {
        SaldoDoEstoque s = c.saldo();
        return new ConferenciaDTO.Produto(s.produtoId(), s.inicial(), s.disponivel(), s.reservado(), s.vendido(), c.reservadoNosPedidos(),
                c.vendidoNosPedidos(), c.certo());
    }
}
