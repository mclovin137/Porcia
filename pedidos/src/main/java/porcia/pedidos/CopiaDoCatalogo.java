package porcia.pedidos;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import porcia.comum.Banco;
import porcia.comum.evento.dto.ProdutoAlterado;

/** O que pedidos sabe sobre produto. Nunca consulta o catálogo: se ele cair, a venda continua. */
@ApplicationScoped
public class CopiaDoCatalogo {

    private final Banco banco;

    CopiaDoCatalogo(Banco banco) {
        this.banco = banco;
    }

    /** Evento repetido ou atrasado não muda nada, porque a versão só cresce. */
    public void aplicar(ProdutoAlterado e) {
        banco.executar("""
                insert into produto (id, nome, preco_centavos, peso_gramas, volume_cm3, ativo, versao) values (?, ?, ?, ?, ?, ?, ?)
                on conflict (id) do update
                   set nome = excluded.nome, preco_centavos = excluded.preco_centavos, peso_gramas = excluded.peso_gramas,
                       volume_cm3 = excluded.volume_cm3, ativo = excluded.ativo, versao = excluded.versao
                 where produto.versao < excluded.versao""",
                e.produtoId(), e.nome(), e.precoCentavos(), e.pesoGramas(), e.volumeCm3(), e.ativo(), e.versao());
    }

    public Map<Long, ProdutoCopia> produtos(Collection<Long> ids) {
        List<ProdutoCopia> achados = banco.listar("select id, nome, preco_centavos, peso_gramas, volume_cm3, ativo from produto where id = any (?)",
                ProdutoCopia::ler, (Object) ids.stream().mapToLong(Long::longValue).toArray());
        return achados.stream().collect(Collectors.toMap(ProdutoCopia::id, Function.identity()));
    }
}
