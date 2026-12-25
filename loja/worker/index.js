/**
 * Loja pública na Cloudflare: serve a página e as fotos, e repassa /api para os serviços no Render, na mesma origem da página (o cookie da sessão
 * continua sendo da própria loja). A administração e as rotas internas não passam por aqui.
 */
const DO_CATALOGO = /^\/api\/produtos(\/\d+)?$/;
const DE_PEDIDOS = /^\/api\/(carrinho(\/itens\/\d+)?|pedidos(\/[0-9a-f-]{36})?|disponibilidade|frete|fila)$/;
const METODOS = new Set(['GET', 'POST', 'PUT', 'DELETE']);
const REPASSAR = ['accept', 'content-type', 'cookie', 'idempotency-key'];
const DEVOLVER = ['content-type', 'set-cookie', 'cache-control', 'retry-after'];
const PRAZO_MS = 25_000;
const CORPO_MAXIMO = 64 * 1024;

export function origem(caminho, env) {
  if (DO_CATALOGO.test(caminho)) return env.CATALOGO;
  if (DE_PEDIDOS.test(caminho)) return env.PEDIDOS;
  return null;
}

const recusar = (status, codigo, mensagem) => Response.json({ codigo, mensagem, detalhe: {} }, { status, headers: { 'Cache-Control': 'no-store' } });

function escolher(cabecalhos, nomes) {
  const saida = new Headers();
  for (const nome of nomes) {
    const valor = cabecalhos.get(nome);
    if (valor !== null) saida.set(nome, valor);
  }
  return saida;
}

export default {
  async fetch(pedido, env) {
    const url = new URL(pedido.url);
    if (!url.pathname.startsWith('/api/')) return env.ASSETS.fetch(pedido);

    const destino = origem(url.pathname, env);
    if (!destino) return recusar(404, 'NAO_ENCONTRADO', 'Caminho não encontrado');
    if (!METODOS.has(pedido.method)) return recusar(405, 'METODO', 'Método não aceito');
    // Outro site não pode comprar em nome de quem está com a loja aberta.
    const vindoDe = pedido.headers.get('origin');
    if (pedido.method !== 'GET' && vindoDe !== null && vindoDe !== url.origin) return recusar(403, 'OUTRA_ORIGEM', 'Pedido de outra página recusado');

    const corpo = pedido.method === 'GET' ? undefined : await pedido.arrayBuffer();
    if (corpo && corpo.byteLength > CORPO_MAXIMO) return recusar(413, 'GRANDE', 'Pedido grande demais');
    try {
      const r = await fetch(new URL(url.pathname + url.search, destino), {
        method: pedido.method, headers: escolher(pedido.headers, REPASSAR), body: corpo, redirect: 'manual', signal: AbortSignal.timeout(PRAZO_MS),
      });
      if (r.status >= 300 && r.status < 400) return recusar(502, 'INDISPONIVEL', 'Serviço indisponível');
      const cabecalhos = escolher(r.headers, DEVOLVER);
      cabecalhos.set('X-Content-Type-Options', 'nosniff');
      return new Response(r.body, { status: r.status, headers: cabecalhos });
    } catch {
      return recusar(503, 'ACORDANDO', 'A loja está acordando');
    }
  },
};
