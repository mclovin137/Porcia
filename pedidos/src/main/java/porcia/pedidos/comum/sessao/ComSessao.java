package porcia.pedidos.comum.sessao;

import jakarta.ws.rs.NameBinding;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** Rotas da sessão anônima: quem chega sem cookie recebe um. */
@NameBinding
@Retention(RetentionPolicy.RUNTIME)
public @interface ComSessao {
}
