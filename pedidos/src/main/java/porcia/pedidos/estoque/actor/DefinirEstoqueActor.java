package porcia.pedidos.estoque.actor;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.comum.registro.dao.IRegistroDAO;
import porcia.comum.registro.dominio.Autor;
import porcia.comum.registro.dominio.Registro;
import porcia.pedidos.estoque.builder.EstoqueBuilder;
import porcia.pedidos.estoque.dao.IEstoqueDAO;
import porcia.pedidos.estoque.dominio.SaldoDoEstoque;
import porcia.pedidos.estoque.dto.SaldoDoEstoqueDTO;

/** Define o total que já entrou na loja. */
@ApplicationScoped
public class DefinirEstoqueActor {

    private final IEstoqueDAO estoque;
    private final IRegistroDAO registros;
    private final EstoqueBuilder builder;

    DefinirEstoqueActor(IEstoqueDAO estoque, IRegistroDAO registros, EstoqueBuilder builder) {
        this.estoque = estoque;
        this.registros = registros;
        this.builder = builder;
    }

    public SaldoDoEstoqueDTO executar(long produto, int inicial) {
        return QuarkusTransaction.requiringNew().call(() -> definir(produto, inicial));
    }

    private SaldoDoEstoqueDTO definir(long produto, int inicial) {
        SaldoDoEstoque saldo = estoque.definirInicial(produto, inicial)
                .orElseThrow(() -> new ErroNegocio(MotivoDaRecusa.CONFLITO, "ESTOQUE_JA_SAIU", "Já foram reservadas ou vendidas mais unidades do que isso"));
        registros.incluir(new Registro(Autor.ADMINISTRACAO, "ESTOQUE_DEFINIDO", "produto " + produto, "inicial " + inicial, UUID.randomUUID()));
        return builder.resposta(saldo);
    }
}
