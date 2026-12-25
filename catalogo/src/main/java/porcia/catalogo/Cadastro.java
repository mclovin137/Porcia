package porcia.catalogo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record Cadastro(@NotBlank @Size(max = 120) String nome, @Size(max = 1000) String descricao, @Min(1) @Max(10_000_000) int precoCentavos,
                @Min(1) @Max(100_000) int pesoGramas, @Min(1) @Max(1_000_000) int volumeCm3, Boolean ativo) {

    String descricaoOuVazia() {
        return descricao == null ? "" : descricao;
    }

    boolean ativoOuSim() {
        return ativo == null || ativo;
    }

    String busca() {
        return Texto.normalizar(nome + " " + descricaoOuVazia());
    }
}
