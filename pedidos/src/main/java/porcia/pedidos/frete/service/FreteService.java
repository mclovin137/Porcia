package porcia.pedidos.frete.service;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import porcia.comum.ErroNegocio;
import porcia.comum.MotivoDaRecusa;
import porcia.pedidos.carrinho.dominio.ItemCarrinho;
import porcia.pedidos.frete.dominio.Carga;
import porcia.pedidos.produto.dominio.ProdutoCopia;

@ApplicationScoped
public class FreteService {

    private final boolean ligado;

    FreteService(@ConfigProperty(name = "porcia.frete.onde") String onde) {
        this.ligado = !"desligado".equals(onde);
    }

    public boolean ligado() {
        return ligado;
    }

    public void exigirDestino(String uf) {
        if (uf == null) {
            throw new ErroNegocio(MotivoDaRecusa.SEM_SENTIDO, "FALTA_DESTINO", "Escolha o estado de entrega");
        }
    }

    /** Produto que saiu da cópia do catálogo não pesa: a compra dele será recusada de qualquer forma. */
    public Carga pesar(List<ItemCarrinho> itens, Map<Long, ProdutoCopia> produtos) {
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

    /** Dois carrinhos com os mesmos produtos e quantidades têm a mesma assinatura, em qualquer ordem. */
    public String assinatura(List<ItemCarrinho> itens) {
        return itens.stream().map(i -> i.produtoId() + "x" + i.quantidade()).sorted().collect(Collectors.joining(","));
    }
}
