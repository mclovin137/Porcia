package porcia.pedidos.aviso.dao;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.UUID;
import porcia.comum.Banco;
import porcia.pedidos.aviso.dominio.DadosDoAviso;

@ApplicationScoped
public class AvisoDAO implements IAvisoDAO {

    private final Banco banco;

    AvisoDAO(Banco banco) {
        this.banco = banco;
    }

    @Override
    public boolean assumir(UUID pedido) {
        return banco.executar("""
                insert into aviso (pedido_id, posse_ate) values (?, now() + interval '1 minute')
                on conflict (pedido_id) do update set posse_ate = excluded.posse_ate
                 where aviso.enviado_em is null and aviso.posse_ate < now()""", pedido) == 1;
    }

    @Override
    public boolean enviado(UUID pedido) {
        return banco.buscar("select 1 from aviso where pedido_id = ? and enviado_em is not null", r -> true, pedido).isPresent();
    }

    @Override
    public void marcarEnviado(UUID pedido) {
        banco.executar("update aviso set enviado_em = now() where pedido_id = ?", pedido);
    }

    @Override
    public DadosDoAviso dados(UUID pedido) {
        List<DadosDoAviso.Linha> linhas = banco.listar("select quantidade, nome, preco_centavos from pedido_item where pedido_id = ? order by produto_id",
                r -> new DadosDoAviso.Linha(r.getInt(1), r.getString(2), r.getInt(3)), pedido);
        return banco.buscar("select email, frete_centavos, total_centavos from pedido where id = ?",
                r -> new DadosDoAviso(pedido, r.getString(1), r.getLong(2), r.getLong(3), linhas), pedido).orElseThrow();
    }
}
