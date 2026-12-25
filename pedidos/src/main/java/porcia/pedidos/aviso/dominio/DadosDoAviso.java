package porcia.pedidos.aviso.dominio;

import java.util.List;
import java.util.UUID;

/** O que entra no e-mail de confirmação. */
public record DadosDoAviso(UUID pedido, String email, long freteCentavos, long totalCentavos, List<Linha> linhas) {

    public record Linha(int quantidade, String nome, int precoCentavos) {
    }
}
