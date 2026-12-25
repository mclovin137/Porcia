package porcia.catalogo;

/** Onde as fotos dos produtos ficam. */
interface Fotos {

    void guardar(String chave, byte[] imagem, String tipo);

    /** Endereço que o navegador abre. Pode vencer: nunca deve ser guardado no banco. */
    String endereco(String chave);
}
