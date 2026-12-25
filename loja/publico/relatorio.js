const $ = (id) => document.getElementById(id);
const numero = new Intl.NumberFormat('pt-BR');
const SVG = 'http://www.w3.org/2000/svg';
const L = 720;
const A = 220;
const M = { cima: 12, direita: 12, baixo: 28, esquerda: 48 };

function svg(tag, atributos, texto) {
  const e = document.createElementNS(SVG, tag);
  for (const [k, v] of Object.entries(atributos)) e.setAttribute(k, v);
  if (texto !== undefined) e.textContent = texto;
  return e;
}

function redondo(maximo) {
  const base = 10 ** Math.floor(Math.log10(maximo || 1));
  return [1, 2, 2.5, 5, 10].map((m) => m * base).find((v) => v >= maximo);
}

/** Uma série por gráfico: cada medida tem a sua escala e nenhuma precisa de legenda. */
function grafico(titulo, serie, campo, { meta, unidade = '' } = {}) {
  const pontos = serie.filter((p) => p[campo] !== null && p[campo] !== undefined);
  if (!pontos.length) return document.createElement('div');
  const teto = redondo(Math.max(meta ?? 0, ...pontos.map((p) => p[campo])));
  const fim = serie.at(-1).t || 1;
  const x = (t) => M.esquerda + (t / fim) * (L - M.esquerda - M.direita);
  const y = (v) => A - M.baixo - (v / teto) * (A - M.cima - M.baixo);
  const desenho = svg('svg', { viewBox: `0 0 ${L} ${A}`, role: 'img', class: 'grafico', 'aria-label': `${titulo}: máximo de ${numero.format(Math.max(...pontos.map((p) => p[campo])))}${unidade}` });
  for (const v of [0, teto / 2, teto]) {
    desenho.append(svg('line', { x1: M.esquerda, x2: L - M.direita, y1: y(v), y2: y(v), class: 'grafico__grade' }),
      svg('text', { x: M.esquerda - 8, y: y(v) + 4, 'text-anchor': 'end' }, numero.format(v)));
  }
  for (let t = 0; t <= fim; t += 30) desenho.append(svg('text', { x: x(t), y: A - 8, 'text-anchor': 'middle' }, `${t} s`));
  if (meta) {
    desenho.append(svg('line', { x1: M.esquerda, x2: L - M.direita, y1: y(meta), y2: y(meta), class: 'grafico__meta' }),
      svg('text', { x: L - M.direita, y: y(meta) - 6, 'text-anchor': 'end', class: 'grafico__meta-texto' }, `meta ${meta}${unidade}`));
  }
  desenho.append(svg('polyline', { points: pontos.map((p) => `${x(p.t).toFixed(1)},${y(p[campo]).toFixed(1)}`).join(' '), class: 'grafico__linha' }));
  const figura = document.createElement('figure');
  const legenda = document.createElement('figcaption');
  legenda.textContent = titulo;
  figura.append(legenda, desenho);
  return figura;
}

function linha(oque, resultado, meta, cumpriu) {
  const tr = document.createElement('tr');
  for (const valor of [oque, resultado, meta]) tr.append(Object.assign(document.createElement('td'), { textContent: valor }));
  const situacao = document.createElement('td');
  situacao.append(Object.assign(document.createElement('span'), { className: `status status--${cumpriu ? 'sucesso' : 'erro'}`, textContent: cumpriu ? 'Cumprida' : 'Não cumprida' }));
  tr.append(situacao);
  return tr;
}

const r = await fetch('relatorio.json').then((x) => (x.ok ? x.json() : null)).catch(() => null);
if (!r) {
  $('resumo').textContent = 'Ainda não há teste publicado. Rode scripts/carga.sh e publique a página de novo.';
} else {
  const c = r.conta;
  $('resumo').textContent = `${numero.format(r.pedido.usuarios)} pessoas navegando e ${r.pedido.comprasPorSegundo} compras por segundo, parte delas disputando os últimos ${c?.disputado ?? 50} itens.`;
  $('linhas').append(
    linha('Unidades vendidas do item disputado', numero.format(c?.vendidas ?? 0), `exatamente ${c?.disputado ?? 50}`, c !== null && c.vendidas === c.disputado),
    linha('Conta do estoque contra os pedidos', c?.certo ? 'Fecha' : 'Não fecha', 'fecha em todos os produtos', c?.certo === true),
    linha('Vitrine, 95% das respostas em até', `${numero.format(r.vitrineP95)} ms`, '150 ms', r.vitrineP95 < 150),
    linha('Checkout, 95% das respostas em até', `${numero.format(r.checkoutP95)} ms`, '400 ms', r.checkoutP95 < 400),
    linha('Respostas com erro', numero.format(r.inesperadas), 'nenhuma', r.inesperadas === 0),
    linha('Compras que o gerador não conseguiu enviar', numero.format(r.naoEnviadas), 'nenhuma', r.naoEnviadas === 0));
  $('metas').hidden = false;
  $('graficos').append(
    grafico('Vitrine: 95% das respostas em até (ms)', r.serie, 'vitrine', { meta: 150, unidade: ' ms' }),
    grafico('Checkout: 95% das respostas em até (ms)', r.serie, 'checkout', { meta: 400, unidade: ' ms' }),
    grafico('Respostas por segundo', r.serie, 'porSegundo'),
    grafico('Réplicas do catálogo no ar', r.serie, 'replicas'));
  $('origem').textContent = `${numero.format(r.vendidos)} pedidos aceitos, ${numero.format(r.esgotados)} recusados por falta de estoque e ${numero.format(r.requisicoes)} chamadas. Medido em ${new Date(r.quando).toLocaleString('pt-BR')}, em ${r.maquina}, versão ${r.commit}. O gerador de carga roda na mesma máquina que a loja.`;
}
