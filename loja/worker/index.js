/**
 * Loja pública na Cloudflare: serve a página e as fotos, e repassa /api para os serviços no Render, na mesma origem da página (o cookie da sessão
 * continua sendo da própria loja). A administração e as rotas internas não passam por aqui.
 */
const DO_CATALOGO = /^\/api\/v1\/produtos(\/\d+)?$/;
const DE_PEDIDOS = /^\/api\/v1\/(carrinho(\/itens\/\d+)?|pedidos(\/[0-9a-f-]{36})?|disponibilidade|frete|fila)$/;
const METODOS = new Set(['GET', 'POST', 'PUT', 'DELETE']);
const REPASSAR = ['accept', 'content-type', 'cookie', 'idempotency-key'];
const DEVOLVER = ['content-type', 'set-cookie', 'cache-control', 'retry-after'];
const REPASSAR_SEGREDO = 'X-Porcia-Borda';
const VISITANTE = 'X-Porcia-Visitante';
const VIZINHANCA = 'X-Porcia-Vizinhanca';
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

/** Uma casa recebe um /64 inteiro em IPv6: contar por endereço deixaria a mesma pessoa trocar de conta a cada compra. */
export function rede(ip, grupos = 4) {
  if (!ip.includes(':')) return ip;
  const [inicio, fim] = ip.split('::');
  const antes = inicio.split(':').filter(Boolean);
  const depois = (fim ?? '').split(':').filter(Boolean);
  const zeros = fim === undefined ? [] : Array(Math.max(0, 8 - antes.length - depois.length)).fill('0');
  return [...antes, ...zeros, ...depois].slice(0, grupos).map((g) => g.toLowerCase().replace(/^0+(?=.)/, '')).join(':');
}

/** Um contrato de IPv6 pode ter um /56 ou um /48 inteiro, com centenas de redes /64. */
const VIZINHANCA_EM_GRUPOS = 3;
const enderecoDe = (pedido) => pedido.headers.get('cf-connecting-ip') ?? 'sem-endereco';
const vizinhancaDe = (pedido) => rede(enderecoDe(pedido), VIZINHANCA_EM_GRUPOS);

/** Marca de quem compra, para o teto de unidades. Pedidos reconhece a mesma rede sem receber o endereço nem a chave: com ela, testar todos os IPv4 leva horas. */
export async function marcaDoVisitante(quem, segredo) {
  const texto = new TextEncoder();
  const chave = await crypto.subtle.importKey('raw', texto.encode(segredo), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const marca = await crypto.subtle.sign('HMAC', chave, texto.encode(`visitante:${quem}`));
  return [...new Uint8Array(marca)].map((b) => b.toString(16).padStart(2, '0')).join('');
}

/** Por endereço, em cada ponto da Cloudflare. A contagem é aproximada: freia quem esvazia a loja, não substitui a fila. */
async function dentroDoLimite(caminho, pedido, env) {
  const uso = caminho === '/api/v1/pedidos'
    ? env.LIMITE_DE_COMPRAS.limit({ key: vizinhancaDe(pedido) })
    : env.LIMITE_DE_ESCRITAS.limit({ key: rede(enderecoDe(pedido)) });
  return (await uso).success;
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

    const compra = pedido.method === 'POST' && url.pathname === '/api/v1/pedidos';
    if (compra && (!env.SEGREDO_DO_VISITANTE || env.SEGREDO_DO_VISITANTE === env.SEGREDO_DA_BORDA)) return recusar(500, 'CONFIGURACAO', 'A loja está sem uma configuração e não pode vender agora.');
    if (pedido.method !== 'GET' && !(await dentroDoLimite(url.pathname, pedido, env))) {
      return recusar(429, 'MUITAS_CHAMADAS', 'Muitas tentativas em pouco tempo. Espere um minuto e tente de novo.');
    }

    const corpo = pedido.method === 'GET' ? undefined : await pedido.arrayBuffer();
    if (corpo && corpo.byteLength > CORPO_MAXIMO) return recusar(413, 'GRANDE', 'Pedido grande demais');
    try {
      const cabecalhosDeIda = escolher(pedido.headers, REPASSAR);
      if (env.SEGREDO_DA_BORDA) cabecalhosDeIda.set(REPASSAR_SEGREDO, `Bearer ${env.SEGREDO_DA_BORDA}`);
      if (compra) {
        cabecalhosDeIda.set(VISITANTE, await marcaDoVisitante(rede(enderecoDe(pedido)), env.SEGREDO_DO_VISITANTE));
        cabecalhosDeIda.set(VIZINHANCA, await marcaDoVisitante(`vizinhanca:${vizinhancaDe(pedido)}`, env.SEGREDO_DO_VISITANTE));
      }
      const r = await fetch(new URL(url.pathname + url.search, destino), {
        method: pedido.method, headers: cabecalhosDeIda, body: corpo, redirect: 'manual', signal: AbortSignal.timeout(PRAZO_MS),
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
