package porcia.pedidos.estoque.dto;

public record SaldoDoEstoqueDTO(long produtoId, int inicial, int disponivel, int reservado, int vendido) {
}
