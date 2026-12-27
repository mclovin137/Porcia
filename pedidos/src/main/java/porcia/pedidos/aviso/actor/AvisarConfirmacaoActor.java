package porcia.pedidos.aviso.actor;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.pedidos.aviso.builder.AvisoBuilder;
import porcia.pedidos.aviso.dao.IAvisoDAO;
import porcia.pedidos.aviso.dominio.DadosDoAviso;
import porcia.pedidos.aviso.integracao.ICorreio;

/**
 * Um e-mail por pedido confirmado. Quem vai enviar toma posse antes. Resta uma janela que nenhum sistema de e-mail fecha: cair entre o envio e a
 * gravação repete a mensagem, com o mesmo Message-ID.
 */
@ApplicationScoped
public class AvisarConfirmacaoActor {

    private final IAvisoDAO avisos;
    private final AvisoBuilder builder;
    private final ICorreio correio;

    AvisarConfirmacaoActor(IAvisoDAO avisos, AvisoBuilder builder, ICorreio correio) {
        this.avisos = avisos;
        this.builder = builder;
        this.correio = correio;
    }

    public void executar(UUID pedido) {
        if (!avisos.assumir(pedido)) {
            if (avisos.enviado(pedido)) {
                return;
            }
            throw new IllegalStateException("outro processo está enviando o aviso do pedido " + pedido);
        }
        DadosDoAviso dados = avisos.dados(pedido);
        correio.confirmar(pedido, dados.email(), "Seu pedido na Pórcia foi confirmado", builder.texto(dados));
        avisos.marcarEnviado(pedido);
    }
}
