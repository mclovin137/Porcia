package porcia.catalogo.foto.integracao;

/** Onde as fotos dos produtos ficam. */
public interface IArmazemDeFotos {

    void guardar(String chave, byte[] imagem, String tipo);

    /** Endereço que o navegador abre. Pode vencer: nunca deve ser guardado no banco. */
    String endereco(String chave);

    default String enderecoOuNulo(String chave) {
        return chave == null ? null : endereco(chave);
    }
}
