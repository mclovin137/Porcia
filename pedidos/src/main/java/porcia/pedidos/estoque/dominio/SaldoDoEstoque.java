package porcia.pedidos.estoque.dominio;

/** {@code inicial = disponivel + reservado + vendido}, em qualquer instante. O banco também cobra esta conta. */
public record SaldoDoEstoque(long produtoId, int inicial, int disponivel, int reservado, int vendido) {
}
