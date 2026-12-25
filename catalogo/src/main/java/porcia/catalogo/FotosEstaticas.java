package porcia.catalogo;

import porcia.comum.ErroNegocio;

/** Na loja pública as fotos são publicadas junto com a página; o endereço não vence e não há envio pela API. */
class FotosEstaticas implements Fotos {

    private final String prefixo;

    FotosEstaticas(String prefixo) {
        this.prefixo = prefixo;
    }

    @Override
    public void guardar(String chave, byte[] imagem, String tipo) {
        throw new ErroNegocio(501, "FOTO_ESTATICA", "Neste ambiente as fotos são publicadas junto com a página");
    }

    @Override
    public String endereco(String chave) {
        return prefixo + chave;
    }
}
