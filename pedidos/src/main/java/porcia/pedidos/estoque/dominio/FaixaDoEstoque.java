package porcia.pedidos.estoque.dominio;

/** O que a loja mostra no lugar do número exato. */
public enum FaixaDoEstoque {
    DISPONIVEL, ULTIMAS_UNIDADES, ESGOTADO;

    private static final int LIMITE_DAS_ULTIMAS = 10;

    public static FaixaDoEstoque de(int disponivel) {
        if (disponivel == 0) {
            return ESGOTADO;
        }
        return disponivel <= LIMITE_DAS_ULTIMAS ? ULTIMAS_UNIDADES : DISPONIVEL;
    }
}
