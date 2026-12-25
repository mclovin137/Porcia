package porcia.pedidos.frete.integracao;

import java.util.Set;
import porcia.pedidos.frete.dominio.Carga;
import porcia.pedidos.frete.dominio.Frete;

/** Estimativa da própria loja, saindo de Goiás: valor fixo por região mais um tanto por quilo. Serve de reserva quando o Ariel não responde. */
public class TransportePorTabela implements ITransporte {

    private static final Set<String> PERTO = Set.of("GO", "DF");
    private static final Set<String> VIZINHOS = Set.of("MG", "MT", "MS", "TO", "BA", "SP");

    @Override
    public Frete cotar(String uf, Carga carga) {
        if (PERTO.contains(uf)) {
            return new Frete(1200 + 100 * carga.pesoKg(), 3, "Estimativa da loja");
        }
        if (VIZINHOS.contains(uf)) {
            return new Frete(2200 + 250 * carga.pesoKg(), 6, "Estimativa da loja");
        }
        return new Frete(3500 + 450 * carga.pesoKg(), 10, "Estimativa da loja");
    }
}
