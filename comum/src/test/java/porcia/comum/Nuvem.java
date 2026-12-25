package porcia.comum;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

/**
 * Emulador da AWS para os testes, com assinatura e políticas conferidas. Os recursos vêm de {@code infra/aws/preparar.py}, o mesmo script
 * do cluster, e o serviço em teste usa a própria identidade: faltou permissão na política, o teste falha.
 */
public class Nuvem implements QuarkusTestResourceLifecycleManager {

    static final String IMAGEM = "floci/floci:2.7.0-compat@sha256:37d3f5ecd1b47105303d609a7aa51a41a0514e0805fc5ff384733a8c2cf9e70a";
    private static final int PORTA = 4566;
    private static final String PASTA = "/preparo";

    private static JsonNode chaves;
    private static String endereco;

    @SuppressWarnings("resource")
    private final GenericContainer<?> floci = new GenericContainer<>(IMAGEM).withExposedPorts(PORTA).withEnv("FLOCI_AUTH_VALIDATE_SIGNATURES", "true")
            .withEnv("FLOCI_SERVICES_IAM_ENFORCEMENT_ENABLED", "true").withEnv("FLOCI_SERVICES_S3_ENFORCE_AUTH", "true")
            .withCopyFileToContainer(MountableFile.forHostPath(raiz().resolve("infra/aws")), PASTA)
            .waitingFor(Wait.forHttp("/_floci/health"));
    private String servico = "catalogo";

    @Override
    public void init(Map<String, String> argumentos) {
        servico = argumentos.getOrDefault("servico", servico);
    }

    @Override
    public Map<String, String> start() {
        floci.start();
        endereco = "http://localhost:" + floci.getMappedPort(PORTA);
        chaves = preparar();
        System.setProperty("aws.accessKeyId", chave(servico)[0]);
        System.setProperty("aws.secretAccessKey", chave(servico)[1]);
        Map<String, String> config = new HashMap<>();
        config.put("porcia.aws.endereco", endereco);
        config.put("porcia.fotos.endereco-publico", endereco);
        return config;
    }

    private JsonNode preparar() {
        try {
            var saida = floci.execInContainer("python3", PASTA + "/preparar.py");
            if (saida.getExitCode() != 0) {
                throw new IllegalStateException(saida.getStderr());
            }
            return new ObjectMapper().readTree(saida.getStdout());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** Identificador e segredo do serviço, nessa ordem. */
    public static String[] chave(String servico) {
        return new String[] {chaves.get(servico).get("id").asText(), chaves.get(servico).get("segredo").asText()};
    }

    public static String endereco() {
        return endereco;
    }

    private static Path raiz() {
        Path pasta = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(pasta.resolve("infra/aws"))) {
            pasta = pasta.getParent();
        }
        return pasta;
    }

    @Override
    public void stop() {
        floci.stop();
    }
}
