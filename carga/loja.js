// Passos da loja usados pelos cenários de carga.
import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

export const BASE = __ENV.LOJA || 'http://porcia.localhost:8080';
// Nem todo sistema resolve *.localhost sozinho.
export const HOSTS = { 'porcia.localhost': '127.0.0.1' };
export const vendidos = new Counter('vendidos');
export const esgotados = new Counter('esgotados');
export const inesperados = new Counter('respostas_inesperadas');
const JSON_ = { 'Content-Type': 'application/json' };

/** Recusa por estoque é resposta certa: não conta como falha HTTP. */
const ESPERADAS = http.expectedStatuses({ min: 200, max: 299 }, 409);

function estranhar(onde, r) {
  inesperados.add(1);
  console.error(`${onde} ${r.status} em ${Math.round(r.timings.duration)} ms: ${r.error || String(r.body).slice(0, 160)}`);
}

export function produtos() {
  return http.get(`${BASE}/api/v1/produtos`).json('itens');
}

export function administrar(metodo, caminho, corpo) {
  const r = http.request(metodo, `${BASE}${caminho}`, corpo ? JSON.stringify(corpo) : null,
    { headers: { ...JSON_, Authorization: `Bearer ${__ENV.PORCIA_ADMIN_TOKEN}` }, tags: { grupo: 'preparo' } });
  if (r.status !== 200) throw new Error(`${caminho} respondeu ${r.status}: ${r.body}`);
  return r.json();
}

/** A conferência do estoque inteira, juntando as páginas. */
export function conferencia() {
  let pagina = administrar('GET', '/api/v1/admin/conferencia');
  const { certo, produtos: todos } = pagina;
  while (pagina.proximo) {
    pagina = administrar('GET', `/api/v1/admin/conferencia?depois=${pagina.proximo}`);
    todos.push(...pagina.produtos);
  }
  return { certo, produtos: todos };
}

/** Uma pessoa vendo a loja: a lista ou uma busca, e a disponibilidade do que apareceu. */
export function navegar() {
  const termo = Math.random() < 0.3 ? ['acucar', 'cafe', 'mel', 'doce'][Math.floor(Math.random() * 4)] : '';
  const r = http.get(`${BASE}/api/v1/produtos?busca=${termo}&pagina=0`, { tags: { grupo: 'vitrine', name: 'vitrine' } });
  if (!check(r, { 'vitrine 200': (x) => x.status === 200 })) { estranhar('vitrine', r); return; }
  const ids = r.json('itens').map((p) => `produto=${p.id}`).join('&');
  if (ids) http.get(`${BASE}/api/v1/disponibilidade?${ids}`, { tags: { grupo: 'disponibilidade', name: 'disponibilidade' } });
}

/** Uma compra de uma sessão nova. Uma em cada dez envia duas vezes, como quem clica de novo, e tem de receber o mesmo pedido. */
export function comprar(itens) {
  http.cookieJar().clear(BASE);
  let carrinho;
  for (const { id, quantidade } of itens) {
    carrinho = http.put(`${BASE}/api/v1/carrinho/itens/${id}`, JSON.stringify({ quantidade }),
      { headers: JSON_, tags: { grupo: 'carrinho', name: 'carrinho' }, responseCallback: ESPERADAS });
    if (carrinho.status !== 200) { estranhar('carrinho', carrinho); return null; }
  }
  const chave = `k6-${__VU}-${__ITER}-${Date.now()}`;
  const enviar = () => http.post(`${BASE}/api/v1/pedidos`, JSON.stringify({ email: `cliente${__VU}@carga.test`, totalCentavos: carrinho.json('totalCentavos') }),
    { headers: { ...JSON_, 'Idempotency-Key': chave }, tags: { grupo: 'checkout', name: 'checkout' }, responseCallback: ESPERADAS });
  const r = enviar();
  if (r.status === 201) {
    vendidos.add(1);
    if (Math.random() < 0.1) {
      const outra = enviar();
      if (!check(outra, { 'repetir devolve o mesmo pedido': (x) => x.status === 200 && x.json('id') === r.json('id') })) estranhar('repetição', outra);
    }
  } else if (r.status === 409 && r.json('codigo') === 'ESGOTADO') esgotados.add(1);
  else estranhar('checkout', r);
  return r;
}
