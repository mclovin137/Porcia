// A promoção: gente navegando com pausa de 5 s entre páginas e compras em ritmo constante, parte delas disputando os últimos 50 itens.
// Uso: scripts/carga.sh (prepara o token, grava as amostras e gera o relatório).
import { sleep } from 'k6';
import { administrar, comprar, HOSTS, navegar, produtos } from './loja.js';

const USUARIOS = Number(__ENV.USUARIOS || 2000);
const COMPRAS = Number(__ENV.COMPRAS || 200);
const SUBIDA = __ENV.SUBIDA || '60s';
const DURACAO = __ENV.DURACAO || '120s';
const DISPUTADO = 50;

export const options = {
  hosts: HOSTS,
  discardResponseBodies: false,
  summaryTrendStats: ['avg', 'med', 'p(95)', 'p(99)', 'max'],
  scenarios: {
    navegar: { executor: 'ramping-vus', exec: 'visitante', startVUs: 0, gracefulRampDown: '10s',
      stages: [{ duration: SUBIDA, target: USUARIOS }, { duration: DURACAO, target: USUARIOS }] },
    comprar: { executor: 'constant-arrival-rate', exec: 'comprador', rate: COMPRAS, timeUnit: '1s', startTime: SUBIDA, duration: DURACAO,
      preAllocatedVUs: COMPRAS * 3, maxVUs: COMPRAS * 6 },
  },
  thresholds: {
    'http_req_duration{grupo:vitrine}': ['p(95)<150'],
    'http_req_duration{grupo:checkout}': ['p(95)<400'],
    'http_req_failed{grupo:vitrine}': ['rate==0'],
    'http_req_failed{grupo:carrinho}': ['rate==0'],
    'http_req_failed{grupo:checkout}': ['rate==0'],
    respostas_inesperadas: ['count==0'],
    dropped_iterations: ['count==0'],
  },
};

/** O primeiro produto é o disputado: exatamente 50 unidades novas à venda. Os outros têm de sobra. */
export function setup() {
  const lista = produtos().map((p) => p.id);
  const contas = {};
  administrar('GET', '/api/v1/admin/conferencia').produtos.forEach((p) => { contas[p.produtoId] = p.reservado + p.vendido; });
  lista.forEach((id, i) => administrar('PUT', `/api/v1/admin/estoque/${id}`, { inicial: (contas[id] || 0) + (i === 0 ? DISPUTADO : 200000) }));
  return { disputado: lista[0], fartos: lista.slice(1), antes: contas[lista[0]] || 0 };
}

export function visitante() {
  navegar();
  sleep(4 + Math.random() * 2);
}

export function comprador({ disputado, fartos }) {
  const sorteado = () => fartos[Math.floor(Math.random() * fartos.length)];
  const itens = [{ id: sorteado(), quantidade: 1 + Math.floor(Math.random() * 2) }];
  if (Math.random() < 0.3) itens.unshift({ id: disputado, quantidade: 1 });
  comprar(itens);
}

export function teardown({ disputado, antes }) {
  let conta;
  for (let i = 0; i < 30; i++) {
    conta = administrar('GET', '/api/v1/admin/conferencia');
    if (conta.produtos.every((p) => p.reservado === 0)) break;
    sleep(2);
  }
  if (!conta.certo) throw new Error('a conta do estoque não fecha');
  const p = conta.produtos.find((x) => x.produtoId === disputado);
  const vendidas = p.vendido - antes;
  console.log(`CONTA ${JSON.stringify({ disputado: DISPUTADO, vendidas, disponivel: p.disponivel, reservado: p.reservado, certo: conta.certo })}`);
  if (vendidas !== DISPUTADO) throw new Error(`disputado: ${vendidas} vendidas de ${DISPUTADO}`);
}

export function handleSummary(dados) {
  return { [__ENV.RESUMO || 'relatorio/resumo.json']: JSON.stringify(dados), stdout: `${JSON.stringify(Object.fromEntries(Object.entries(dados.metrics)
    .filter(([n]) => /vitrine|checkout|vendidos|esgotados|inesperadas|dropped/.test(n)).map(([n, m]) => [n, m.values])), null, 1)}\n` };
}
