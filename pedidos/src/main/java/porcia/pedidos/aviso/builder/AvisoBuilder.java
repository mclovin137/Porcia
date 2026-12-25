package porcia.pedidos.aviso.builder;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Locale;
import porcia.pedidos.aviso.dominio.DadosDoAviso;

@ApplicationScoped
public class AvisoBuilder {

    public String texto(DadosDoAviso d) {
        StringBuilder t = new StringBuilder("Olá! O pagamento foi aprovado e o pedido ").append(d.pedido()).append(" está confirmado.\n\n");
        for (DadosDoAviso.Linha l : d.linhas()) {
            t.append(l.quantidade()).append(" x ").append(l.nome()).append(", ").append(reais((long) l.quantidade() * l.precoCentavos())).append('\n');
        }
        if (d.freteCentavos() > 0) {
            t.append("Frete, ").append(reais(d.freteCentavos())).append('\n');
        }
        return t.append("\nTotal: ").append(reais(d.totalCentavos()))
                .append("\n\nA Pórcia é um projeto de estudo: nada foi cobrado e nada será entregue.\n").toString();
    }

    private static String reais(long centavos) {
        return "R$ " + String.format(Locale.of("pt", "BR"), "%,.2f", centavos / 100.0);
    }
}
