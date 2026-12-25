package porcia.pedidos;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.jboss.logging.Logger;
import porcia.comum.Banco;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;

/**
 * Guarda a cotação que a pessoa viu e a usa no checkout, enquanto o carrinho e o destino forem os mesmos. Assim o valor não muda na hora de pagar e a
 * compra não depende do Ariel.
 */
@ApplicationScoped
class Fretes {

    private static final Logger REGISTRO = Logger.getLogger(Fretes.class);
    static final Frete NENHUM = new Frete(0, 0, "");

    private final Banco banco;
    private final CopiaDoCatalogo catalogo;
    private final Transporte reserva = new TransportePorTabela();
    private final Transporte principal;
    private final long validadeSegundos;

    Fretes(Banco banco, CopiaDoCatalogo catalogo, ConfiguracaoDoFrete c, ObjectMapper json) {
        this.banco = banco;
        this.catalogo = catalogo;
        this.validadeSegundos = c.validade().toSeconds();
        this.principal = switch (c.onde()) {
            case "desligado" -> null;
            case "tabela" -> reserva;
            case "ariel" -> new TransporteNoAriel(c, json);
            default -> throw new IllegalArgumentException("porcia.frete.onde desconhecido: " + c.onde());
        };
    }

    boolean ligado() {
        return principal != null;
    }

    Frete cotar(String sessao, String uf, List<ItemCarrinho> itens) {
        if (!ligado()) {
            return NENHUM;
        }
        if (uf == null) {
            throw new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "FALTA_DESTINO", "Escolha o estado de entrega");
        }
        String carrinho = resumir(itens);
        return guardada(sessao, uf, carrinho).orElseGet(() -> guardar(sessao, uf, carrinho, calcular(uf, pesar(itens))));
    }

    private Frete calcular(String uf, Carga carga) {
        try {
            return principal.cotar(uf, carga);
        } catch (RuntimeException e) {
            REGISTRO.warnf("frete pela tabela da loja: %s", e.getMessage());
            return reserva.cotar(uf, carga);
        }
    }

    private Optional<Frete> guardada(String sessao, String uf, String carrinho) {
        return banco.buscar("select centavos, prazo_dias, transportadora from frete_cotado where sessao = ? and uf = ? and carrinho = ? and vence_em > now()",
                r -> new Frete(r.getLong(1), r.getInt(2), r.getString(3)), sessao, uf, carrinho);
    }

    private Frete guardar(String sessao, String uf, String carrinho, Frete f) {
        banco.executar("""
                insert into frete_cotado (sessao, uf, carrinho, centavos, prazo_dias, transportadora, vence_em)
                values (?, ?, ?, ?, ?, ?, now() + make_interval(secs => ?))
                on conflict (sessao) do update
                   set uf = excluded.uf, carrinho = excluded.carrinho, centavos = excluded.centavos, prazo_dias = excluded.prazo_dias,
                       transportadora = excluded.transportadora, vence_em = excluded.vence_em""",
                sessao, uf, carrinho, f.centavos(), f.prazoDias(), f.transportadora(), (double) validadeSegundos);
        return f;
    }

    private Carga pesar(List<ItemCarrinho> itens) {
        Map<Long, ProdutoCopia> produtos = catalogo.produtos(itens.stream().map(ItemCarrinho::produtoId).toList());
        long peso = 0;
        long volume = 0;
        long valor = 0;
        for (ItemCarrinho i : itens) {
            ProdutoCopia p = produtos.get(i.produtoId());
            if (p != null) {
                peso += (long) p.pesoGramas() * i.quantidade();
                volume += (long) p.volumeCm3() * i.quantidade();
                valor += (long) p.precoCentavos() * i.quantidade();
            }
        }
        return new Carga(peso, volume, valor);
    }

    private static String resumir(List<ItemCarrinho> itens) {
        return itens.stream().map(i -> i.produtoId() + "x" + i.quantidade()).sorted().collect(Collectors.joining(","));
    }
}
