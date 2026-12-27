package porcia.pedidos.frete.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.List;
import org.jboss.logging.Logger;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.configuracao.IConfiguracaoDoFrete;
import porcia.pedidos.frete.dao.IFreteDAO;
import porcia.pedidos.frete.dominio.Carga;
import porcia.pedidos.frete.dominio.Frete;
import porcia.pedidos.frete.integracao.ITransporte;
import porcia.pedidos.frete.integracao.TransportePorTabela;
import porcia.pedidos.frete.service.FreteService;
import porcia.pedidos.produto.dao.IProdutoCopiaDAO;

/**
 * Guarda a cotação que a pessoa viu e a usa no checkout, enquanto o carrinho e o destino forem os mesmos. Assim o valor não muda na hora de pagar e a
 * compra não depende do Ariel.
 */
@ApplicationScoped
public class CotarFreteActor {

    private static final Logger REGISTRO = Logger.getLogger(CotarFreteActor.class);

    private final IFreteDAO fretes;
    private final FreteService service;
    private final IProdutoCopiaDAO produtos;
    private final ITransporte transporte;
    private final ITransporte reserva = new TransportePorTabela();
    private final Duration validade;

    CotarFreteActor(IFreteDAO fretes, FreteService service, IProdutoCopiaDAO produtos, ITransporte transporte, IConfiguracaoDoFrete configuracao) {
        this.fretes = fretes;
        this.service = service;
        this.produtos = produtos;
        this.transporte = transporte;
        this.validade = configuracao.validade();
    }

    public Frete executar(String sessao, String uf, List<ItemCarrinho> itens) {
        if (!service.ligado()) {
            return Frete.NENHUM;
        }
        service.exigirDestino(uf);
        String carrinho = service.assinatura(itens);
        return fretes.buscarValida(sessao, uf, carrinho).orElseGet(() -> {
            Frete novo = calcular(uf, service.pesar(itens, produtos.buscar(itens.stream().map(ItemCarrinho::produtoId).toList())));
            fretes.guardar(sessao, uf, carrinho, novo, validade);
            return novo;
        });
    }

    private Frete calcular(String uf, Carga carga) {
        try {
            return transporte.cotar(uf, carga);
        } catch (RuntimeException e) {
            REGISTRO.warnf("frete pela tabela da loja: %s", e.getMessage());
            return reserva.cotar(uf, carga);
        }
    }
}
