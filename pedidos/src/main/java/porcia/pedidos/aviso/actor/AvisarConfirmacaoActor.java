package porcia.pedidos.aviso.actor;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.comum.evento.dto.EventoDTO;
import porcia.pedidos.aviso.builder.AvisoBuilder;
import porcia.pedidos.aviso.dao.IAvisoDAO;
import porcia.pedidos.aviso.dominio.DadosDoAviso;
import porcia.pedidos.aviso.integracao.ICorreio;
import porcia.pedidos.evento.dao.IInboxDAO;

/**
 * Um e-mail por pedido confirmado. Quem vai enviar toma posse antes. Resta uma janela que nenhum sistema de e-mail fecha: cair entre o envio e a
 * gravação repete a mensagem, com o mesmo Message-ID. O envio acontece sem transação aberta; o que o registra e a inbox são gravados juntos, depois.
 */
@ApplicationScoped
public class AvisarConfirmacaoActor {

    private final IAvisoDAO avisos;
    private final AvisoBuilder builder;
    private final ICorreio correio;
    private final IInboxDAO inbox;

    AvisarConfirmacaoActor(IAvisoDAO avisos, AvisoBuilder builder, ICorreio correio, IInboxDAO inbox) {
        this.avisos = avisos;
        this.builder = builder;
        this.correio = correio;
        this.inbox = inbox;
    }

    public void executar(UUID pedido, EventoDTO origem) {
        if (!avisos.assumir(pedido)) {
            if (avisos.enviado(pedido)) {
                inbox.registrar(origem.id(), origem.tipo());
                return;
            }
            throw new IllegalStateException("outro processo está enviando o aviso do pedido " + pedido);
        }
        DadosDoAviso dados = avisos.dados(pedido);
        correio.confirmar(pedido, dados.email(), "Seu pedido na Pórcia foi confirmado", builder.texto(dados));
        QuarkusTransaction.requiringNew().run(() -> {
            avisos.marcarEnviado(pedido);
            inbox.registrar(origem.id(), origem.tipo());
        });
    }
}
