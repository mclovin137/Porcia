package porcia.catalogo.foto.integracao;

import java.time.Duration;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public class ArmazemDeFotosS3 implements IArmazemDeFotos {

    private final S3Client s3;
    private final S3Presigner assinador;
    private final String balde;
    private final Duration validade;

    public ArmazemDeFotosS3(S3Client s3, S3Presigner assinador, String balde, Duration validade) {
        this.s3 = s3;
        this.assinador = assinador;
        this.balde = balde;
        this.validade = validade;
    }

    @Override
    public void guardar(String chave, byte[] imagem, String tipo) {
        s3.putObject(r -> r.bucket(balde).key(chave).contentType(tipo).cacheControl("private, max-age=31536000, immutable"), RequestBody.fromBytes(imagem));
    }

    @Override
    public String endereco(String chave) {
        return assinador.presignGetObject(p -> p.signatureDuration(validade).getObjectRequest(g -> g.bucket(balde).key(chave))).url().toString();
    }
}
