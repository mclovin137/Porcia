package porcia.comum.evento.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** O catálogo mudou um produto. {@code versao} só cresce: quem recebe fora de ordem ignora a mais velha. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProdutoAlterado(long produtoId, long versao, String nome, int precoCentavos, int pesoGramas, int volumeCm3, boolean ativo) {
}
