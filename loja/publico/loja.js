import { chamar } from './chamar.js';

const $ = (id) => document.getElementById(id);
const reais = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const preco = (centavos) => reais.format(centavos / 100);
const CHAVE = 'porcia-chave';

let busca = '';
let pagina = 0;
let rodada = 0;
let carrinho = { itens: [], totalCentavos: 0, pedeFrete: false };
let frete = null;

const ESTADOS = 'AC AL AM AP BA CE DF ES GO MA MG MS MT PA PB PE PI PR RJ RN RO RR RS SC SE SP TO'.split(' ');

/** Texto sempre entra por textContent: nome de produto nunca é interpretado como HTML. */
function el(tag, props = {}, ...filhos) {
  const e = Object.assign(document.createElement(tag), props);
  e.append(...filhos.filter((f) => f !== null));
  return e;
}

document.addEventListener('sono', (e) => { $('acordando').hidden = !e.detail; });

// --- vitrine

function cartao(p, faixa) {
  const esgotado = faixa === 'ESGOTADO';
  const botao = el('button', { type: 'button', className: 'btn btn--secundario btn--pequeno', disabled: esgotado, ariaLabel: esgotado ? `${p.nome} esgotado` : `Adicionar ${p.nome} ao carrinho`, onclick: () => colocar(p, botao) },
    esgotado ? 'Esgotado' : 'Adicionar');
  return el('li', { className: 'produto' },
    el('img', { className: 'produto__foto', src: p.foto ?? 'icone.svg', alt: '', loading: 'lazy', width: 480, height: 480 }),
    el('h2', { textContent: p.nome }),
    el('p', { className: 'produto__descricao', textContent: p.descricao }),
    el('div', { className: 'produto__linha' },
      el('span', {}, el('span', { className: 'produto__preco', textContent: preco(p.precoCentavos) }),
        faixa === 'ULTIMAS_UNIDADES' ? el('span', { className: 'produto__faixa', textContent: 'Últimas unidades' }) : null),
      botao));
}

async function mostrar(continuar = false) {
  const esta = ++rodada;
  pagina = continuar ? pagina + 1 : 0;
  const lista = $('produtos');
  lista.setAttribute('aria-busy', 'true');
  if (!continuar && !lista.children.length) {
    lista.replaceChildren(...Array.from({ length: 8 }, () => el('li', { className: 'produto' }, el('div', { className: 'skeleton produto__foto' }))));
  }
  try {
    const r = await chamar(`/api/v1/produtos?busca=${encodeURIComponent(busca)}&pagina=${pagina}`);
    const faixas = r.itens.length ? await chamar(`/api/v1/disponibilidade?${r.itens.map((p) => `produto=${p.id}`).join('&')}`).catch(() => ({})) : {};
    if (esta !== rodada) return;   // uma busca mais nova já respondeu
    const cartoes = r.itens.map((p) => cartao(p, faixas[p.id] ?? 'ESGOTADO'));
    if (continuar) lista.append(...cartoes); else lista.replaceChildren(...cartoes);
    if (!lista.children.length) {
      lista.append(el('li', { className: 'vazio' }, el('p', { className: 'vazio__titulo', textContent: 'Nenhum produto encontrado' }),
        el('p', { className: 'vazio__texto', textContent: 'Tente outra palavra ou apague a busca para ver tudo.' })));
    }
    $('mais').hidden = !r.temMais;
  } catch (e) {
    if (esta === rodada) lista.replaceChildren(el('li', { className: 'vazio' }, el('p', { textContent: e.message }), el('button', { type: 'button', className: 'btn', onclick: () => mostrar() }, 'Tentar de novo')));
  } finally {
    if (esta === rodada) lista.setAttribute('aria-busy', 'false');
  }
}

let espera;
$('termo').addEventListener('input', () => {
  clearTimeout(espera);
  espera = setTimeout(() => { busca = $('termo').value.trim(); mostrar(); }, 250);
});
$('busca').addEventListener('submit', (e) => { e.preventDefault(); busca = $('termo').value.trim(); mostrar(); });
$('mais').addEventListener('click', () => mostrar(true));

// --- carrinho

function receber(novo) {
  carrinho = novo;
  $('contagem').textContent = novo.itens.reduce((n, i) => n + i.quantidade, 0);
  const vazio = novo.itens.length === 0;
  $('itens').replaceChildren(...(vazio ? [el('p', { className: 'texto-suave', textContent: 'Nada aqui ainda. Escolha um produto na loja.' })] : novo.itens.map(linha)));
  $('checkout').hidden = vazio;
  $('campo-uf').hidden = !novo.pedeFrete;
  cotar();
}

/** O frete depende do carrinho e do destino: qualquer mudança pede outra cotação. */
async function cotar() {
  const uf = $('uf').value;
  frete = null;
  mostrarTotal();
  if (!carrinho.pedeFrete || !uf || !carrinho.itens.length) return;
  $('frete').textContent = 'Calculando o frete';
  const pedido = carrinho;
  try {
    const f = await chamar(`/api/v1/frete?uf=${uf}`);
    if (pedido !== carrinho || uf !== $('uf').value) return;   // o carrinho mudou enquanto a cotação vinha
    frete = f;
    $('frete').textContent = `Frete ${preco(f.centavos)}, até ${f.prazoDias} dias úteis. ${f.transportadora}`;
  } catch (e) {
    $('frete').textContent = e.message;
  }
  mostrarTotal();
}

const total = () => carrinho.totalCentavos + (frete?.centavos ?? 0);

function mostrarTotal() {
  if (!carrinho.pedeFrete || !$('uf').value) $('frete').textContent = '';
  $('total').textContent = preco(total());
}

$('uf').append(...ESTADOS.map((uf) => el('option', { value: uf, textContent: uf })));
$('uf').addEventListener('change', () => { $('campo-uf').dataset.estado = $('uf').value ? 'ok' : 'erro'; cotar(); });

function linha(i) {
  const quantidade = el('select', { ariaLabel: `Quantidade de ${i.nome}`, onchange: (e) => mexer(i.produtoId, Number(e.target.value)) },
    ...Array.from({ length: 10 }, (_, n) => el('option', { value: n + 1, textContent: n + 1, selected: n + 1 === i.quantidade })));
  const aviso = !i.aVenda ? 'Saiu de linha. Remova para continuar.' : i.precoAnterior ? `O preço mudou: era ${preco(i.precoAnterior)}.` : null;
  return el('div', { className: 'linha' },
    el('p', {}, i.nome, el('br'), el('span', { className: 'texto-suave', textContent: preco(i.precoCentavos) })), quantidade,
    el('button', { type: 'button', className: 'btn btn--fantasma btn--pequeno', ariaLabel: `Remover ${i.nome}`, onclick: () => mexer(i.produtoId, 0) }, 'Remover'),
    aviso ? el('p', { className: 'linha__aviso', textContent: aviso }) : null);
}

async function mexer(produto, quantidade) {
  try {
    receber(await chamar(`/api/v1/carrinho/itens/${produto}`, quantidade ? { metodo: 'PUT', corpo: { quantidade } } : { metodo: 'DELETE' }));
    $('erro-compra').textContent = '';
  } catch (e) {
    $('erro-compra').textContent = e.message;
  }
}

async function colocar(p, botao) {
  botao.disabled = true;
  const atual = carrinho.itens.find((i) => i.produtoId === p.id)?.quantidade ?? 0;
  try {
    receber(await chamar(`/api/v1/carrinho/itens/${p.id}`, { metodo: 'PUT', corpo: { quantidade: Math.min(atual + 1, 10) } }));
    window.Ui.toast(`${p.nome} está no carrinho`);
  } catch (e) {
    window.Ui.toast(e.message);
  } finally {
    botao.disabled = false;
  }
}

$('abrir-carrinho').addEventListener('click', () => $('carrinho').showModal());
$('fechar-carrinho').addEventListener('click', () => $('carrinho').close());

// --- compra

/** A mesma chave vale até a compra terminar, mesmo se a página recarregar: enviar duas vezes devolve o mesmo pedido. */
function chaveDaCompra() {
  let chave = null;
  try { chave = sessionStorage.getItem(CHAVE); } catch { /* sem armazenamento, a chave vive só nesta página */ }
  chave ??= chaveDaCompra.atual ?? crypto.randomUUID();
  chaveDaCompra.atual = chave;
  try { sessionStorage.setItem(CHAVE, chave); } catch { /* idem */ }
  return chave;
}

function esquecerChave() {
  chaveDaCompra.atual = null;
  try { sessionStorage.removeItem(CHAVE); } catch { /* idem */ }
}

for (const opcao of document.querySelectorAll('[name=cenario]')) {
  opcao.addEventListener('change', () => { document.querySelector('.simulacao summary').textContent = `Pagamento falso: ${opcao.parentElement.textContent.trim().toLowerCase()}`; });
}

$('checkout').addEventListener('submit', async (e) => {
  e.preventDefault();
  const email = $('email').value.trim();
  const valido = $('email').checkValidity() && email !== '';
  $('campo-email').dataset.estado = valido ? 'ok' : 'erro';
  $('email').setAttribute('aria-invalid', String(!valido));
  if (!valido) { $('email').focus(); return; }
  if (carrinho.pedeFrete && !frete) {
    $('campo-uf').dataset.estado = $('uf').value ? 'ok' : 'erro';
    $('uf').focus();
    return;
  }

  const botao = $('comprar');
  botao.setAttribute('aria-busy', 'true');
  botao.disabled = true;
  $('erro-compra').textContent = '';
  try {
    const pedido = await comprarNaVez(email);
    esquecerChave();
    $('carrinho').close();
    receber(await chamar('/api/v1/carrinho'));
    mostrar();
    acompanhar(pedido);
  } catch (erro) {
    $('erro-compra').textContent = await explicar(erro);
  } finally {
    botao.removeAttribute('aria-busy');
    botao.disabled = false;
  }
});

/** Se houver fila, espera a vez e compra sozinho: a pessoa não precisa ficar clicando. */
async function comprarNaVez(email) {
  for (;;) {
    try {
      return await comprar(email);
    } catch (erro) {
      if (erro.codigo !== 'FILA') throw erro;
      let lugar = { liberado: false, ...erro.detalhe };
      $('erro-compra').dataset.fila = 'sim';
      while (!lugar.liberado) {
        $('erro-compra').textContent = `Muita gente comprando agora. Você é o número ${lugar.posicao} da fila, cerca de ${lugar.esperaSegundos} s. Deixe esta tela aberta: a compra segue sozinha.`;
        await new Promise((r) => setTimeout(r, 2000));
        lugar = await chamar('/api/v1/fila', { metodo: 'POST' });
      }
      delete $('erro-compra').dataset.fila;
      $('erro-compra').textContent = '';
    }
  }
}

function comprar(email) {
  return chamar('/api/v1/pedidos', {
    metodo: 'POST', cabecalhos: { 'Idempotency-Key': chaveDaCompra() },
    corpo: { email, totalCentavos: total(), cenario: document.querySelector('[name=cenario]:checked').value, uf: carrinho.pedeFrete ? $('uf').value : null },
  });
}

async function explicar(erro) {
  if (erro.codigo === 'CHAVE_REUTILIZADA') {
    esquecerChave();
    return 'A compra anterior já tinha sido registrada. Confira os dados e toque em Comprar para fazer outra.';
  }
  if (['TOTAL_MUDOU', 'ESGOTADO', 'FORA_DE_LINHA', 'CARRINHO_VAZIO'].includes(erro.codigo)) {
    receber(await chamar('/api/v1/carrinho').catch(() => carrinho));
    mostrar();
  }
  if (erro.codigo === 'TOTAL_MUDOU') return `O total mudou para ${preco(erro.detalhe.totalCentavos)}. Se concordar, toque em Comprar de novo.`;
  if (erro.codigo === 'ESGOTADO') return `${erro.message}. Diminua a quantidade ou remova o produto.`;
  return erro.message;
}

// --- pedido

const TEXTOS = {
  RESERVADO: ['Estamos processando o pagamento', 'Seus produtos estão reservados.'],
  EM_ANALISE: ['Pagamento em análise', 'O pagamento ainda não respondeu. Seus produtos continuam reservados por até 10 minutos e esta tela se atualiza sozinha.'],
  CONFIRMADO: ['Pedido confirmado', 'O pagamento foi aprovado.'],
  RECUSADO: ['Pagamento recusado', 'Nada foi cobrado e os produtos voltaram para a loja.'],
  EXPIRADO: ['A reserva venceu', 'O pagamento não respondeu a tempo. Nada foi cobrado e os produtos voltaram para a loja.'],
};

function desenharPedido(p) {
  const [titulo, texto] = TEXTOS[p.estado];
  $('titulo-pedido').textContent = titulo;
  $('texto-pedido').textContent = p.avisadoEm ? `${texto} A confirmação já saiu por e-mail.` : texto;
  $('itens-pedido').replaceChildren(...p.itens.map((i) => el('li', { textContent: `${i.quantidade} x ${i.nome}, ${preco(i.precoCentavos * i.quantidade)}` })));
  $('numero-pedido').textContent = `${p.freteCentavos ? `Frete ${preco(p.freteCentavos)}. ` : ''}Total ${preco(p.totalCentavos)}. Pedido ${p.id}`;
}

async function acompanhar(p) {
  desenharPedido(p);
  $('pedido').showModal();
  for (let i = 0; $('pedido').open && i < 400; i++) {
    const pendente = p.estado === 'RESERVADO' || p.estado === 'EM_ANALISE' || (p.estado === 'CONFIRMADO' && !p.avisadoEm && i < 15);
    if (!pendente) return;
    await new Promise((r) => setTimeout(r, 2000));
    try { p = await chamar(`/api/v1/pedidos/${p.id}`); desenharPedido(p); } catch { /* tenta na próxima volta */ }
  }
}
$('fechar-pedido').addEventListener('click', () => $('pedido').close());

mostrar();
chamar('/api/v1/carrinho').then(receber).catch(() => receber(carrinho));
