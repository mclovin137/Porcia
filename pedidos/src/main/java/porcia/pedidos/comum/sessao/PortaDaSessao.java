package porcia.pedidos.comum.sessao;

import jakarta.inject.Provider;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.NewCookie;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@jakarta.ws.rs.ext.Provider
@ComSessao
public class PortaDaSessao implements ContainerRequestFilter, ContainerResponseFilter {

    public static final String COOKIE = "porcia_sessao";
    private static final String NOVA = PortaDaSessao.class.getName() + ".nova";
    private static final Pattern FORMATO = Pattern.compile("[0-9a-f]{64}");
    private static final int TRINTA_DIAS = 30 * 24 * 60 * 60;

    private final SecureRandom sorteio = new SecureRandom();
    private final Sessao sessao;
    private final Provider<Boolean> segura;

    PortaDaSessao(Sessao sessao, @ConfigProperty(name = "porcia.sessao.segura") Provider<Boolean> segura) {
        this.sessao = sessao;
        this.segura = segura;
    }

    @Override
    public void filter(ContainerRequestContext pedido) {
        Cookie cookie = pedido.getCookies().get(COOKIE);
        if (cookie != null && FORMATO.matcher(cookie.getValue()).matches()) {
            sessao.definir(cookie.getValue());
            return;
        }
        byte[] acaso = new byte[32];
        sorteio.nextBytes(acaso);
        String nova = HexFormat.of().formatHex(acaso);
        pedido.setProperty(NOVA, nova);
        sessao.definir(nova);
    }

    @Override
    public void filter(ContainerRequestContext pedido, ContainerResponseContext resposta) {
        resposta.getHeaders().putSingle("Cache-Control", "no-store");
        if (pedido.getProperty(NOVA) instanceof String nova) {
            resposta.getHeaders().add("Set-Cookie", new NewCookie.Builder(COOKIE).value(nova).path("/api").maxAge(TRINTA_DIAS).httpOnly(true)
                    .secure(segura.get()).sameSite(NewCookie.SameSite.LAX).build());
        }
    }
}
