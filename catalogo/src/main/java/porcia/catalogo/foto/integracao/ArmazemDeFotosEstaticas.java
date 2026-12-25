package porcia.catalogo.foto.integracao;

/** Na loja pública as fotos são publicadas junto com a página, com o resumo do conteúdo como nome. O endereço não vence. */
public class ArmazemDeFotosEstaticas implements IArmazemDeFotos {

    private final String prefixo;

    public ArmazemDeFotosEstaticas(String prefixo) {
        this.prefixo = prefixo;
    }

    /** Nada a guardar aqui: {@code loja/montar.sh} publica o mesmo arquivo com o mesmo nome. */
    @Override
    public void guardar(String chave, byte[] imagem, String tipo) {
        // a foto já está publicada, ou será na próxima publicação da página
    }

    @Override
    public String endereco(String chave) {
        return prefixo + chave.substring(chave.lastIndexOf('/') + 1);
    }
}
