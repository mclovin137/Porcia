package porcia.pedidos;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import porcia.comum.Banco;

/**
 * Um e-mail por pedido confirmado. Quem vai enviar toma posse por um minuto; se o processo cair, outro assume depois disso. Resta uma janela que nenhum
 * sistema de e-mail fecha: cair entre o envio e a gravação repete a mensagem, com o mesmo Message-ID.
 */
@ApplicationScoped
class Avisos {

    private final Banco banco;
    private final Correio correio;

    Avisos(Banco banco, Correio correio) {
        this.banco = banco;
        this.correio = correio;
    }

    void confirmar(UUID pedido) {
        if (!assumir(pedido)) {
            if (enviado(pedido)) {
                return;
            }
            throw new IllegalStateException("outro processo está enviando o aviso do pedido " + pedido);
        }
        record Destino(String email, long frete, long total) {
        }
        Destino d = banco.buscar("select email, frete_centavos, total_centavos from pedido where id = ?",
                r -> new Destino(r.getString(1), r.getLong(2), r.getLong(3)),
                pedido).orElseThrow();
        correio.confirmar(pedido, d.email(), "Seu pedido na Pórcia foi confirmado", texto(pedido, d.frete(), d.total()));
        banco.executar("update aviso set enviado_em = now() where pedido_id = ?", pedido);
    }

    private boolean assumir(UUID pedido) {
        return banco.executar("""
                insert into aviso (pedido_id, posse_ate) values (?, now() + interval '1 minute')
                on conflict (pedido_id) do update set posse_ate = excluded.posse_ate
                 where aviso.enviado_em is null and aviso.posse_ate < now()""", pedido) == 1;
    }

    private boolean enviado(UUID pedido) {
        return banco.buscar("select 1 from aviso where pedido_id = ? and enviado_em is not null", r -> true, pedido).isPresent();
    }

    private String texto(UUID pedido, long frete, long total) {
        StringBuilder t = new StringBuilder("Olá! O pagamento foi aprovado e o pedido ").append(pedido).append(" está confirmado.\n\n");
        banco.listar("select quantidade, nome, preco_centavos from pedido_item where pedido_id = ? order by produto_id",
                r -> r.getInt(1) + " x " + r.getString(2) + ", " + reais((long) r.getInt(1) * r.getInt(3)), pedido).forEach(l -> t.append(l).append('\n'));
        if (frete > 0) {
            t.append("Frete, ").append(reais(frete)).append('\n');
        }
        return t.append("\nTotal: ").append(reais(total)).append("\n\nA Pórcia é um projeto de estudo: nada foi cobrado e nada será entregue.\n").toString();
    }

    static String reais(long centavos) {
        return "R$ " + String.format(java.util.Locale.of("pt", "BR"), "%,.2f", centavos / 100.0);
    }
}
