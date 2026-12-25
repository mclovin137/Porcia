/** Conversa com a API da loja. Uma chamada que pode ser repetida espera o serviço acordar, em vez de falhar. */
const ACORDANDO = new Set([502, 503, 504]);
const PACIENCIA_MS = 120_000;
const INTERVALO_MS = 4_000;

export class Recusa extends Error {
  constructor(status, corpo) {
    super(corpo?.mensagem ?? 'A loja não conseguiu responder. Tente de novo.');
    this.status = status;
    this.codigo = corpo?.codigo ?? 'FALHA';
    this.detalhe = corpo?.detalhe ?? {};
  }
}

const pausa = (ms) => new Promise((r) => setTimeout(r, ms));

function sono(dormindo) {
  document.dispatchEvent(new CustomEvent('sono', { detail: dormindo }));
}

/** Leitura, PUT, DELETE e compra com chave de idempotência podem ser repetidos sem efeito extra; é só o que esta loja usa. */
export async function chamar(caminho, { metodo = 'GET', corpo, cabecalhos = {} } = {}) {
  const limite = Date.now() + PACIENCIA_MS;
  for (;;) {
    let resposta;
    try {
      resposta = await fetch(caminho, {
        method: metodo,
        headers: { ...(corpo ? { 'Content-Type': 'application/json' } : {}), ...cabecalhos },
        body: corpo ? JSON.stringify(corpo) : undefined,
      });
    } catch {
      resposta = null;
    }
    if (resposta && !ACORDANDO.has(resposta.status)) {
      sono(false);
      const texto = await resposta.text();
      let dados = null;
      try { dados = texto ? JSON.parse(texto) : null; } catch { /* resposta sem JSON vira a mensagem padrão */ }
      if (!resposta.ok) throw new Recusa(resposta.status, dados);
      return dados;
    }
    if (Date.now() > limite) throw new Recusa(resposta?.status ?? 0, null);
    sono(true);
    await pausa(INTERVALO_MS);
  }
}
