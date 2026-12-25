package porcia.pedidos.pedido.dominio;

import porcia.pagamento.cobranca.dominio.Cenario;

/** O que a pessoa pediu. {@code totalCentavos} é o valor que ela viu e aceitou; {@code uf} pode ser nulo com o frete desligado. */
public record DadosDaCompra(String email, long totalCentavos, Cenario cenario, String uf) {
}
