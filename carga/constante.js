// Carga leve e constante para rodar enquanto algo muda no cluster (publicação, queda, escala). Nenhuma resposta pode falhar.
import { administrar, comprar, HOSTS, navegar, produtos } from './loja.js';

const TOLERAR = __ENV.TOLERAR_FALHAS === 'sim';

export const options = {
  hosts: HOSTS,
  scenarios: {
    navegar: { executor: 'constant-arrival-rate', exec: 'visitante', rate: Number(__ENV.PAGINAS || 40), timeUnit: '1s', duration: __ENV.DURACAO || '90s', preAllocatedVUs: 60, maxVUs: 400 },
    comprar: { executor: 'constant-arrival-rate', exec: 'comprador', rate: Number(__ENV.COMPRAS || 10), timeUnit: '1s', duration: __ENV.DURACAO || '90s', preAllocatedVUs: 40, maxVUs: 300 },
  },
  thresholds: TOLERAR ? {} : { http_req_failed: ['rate==0'], respostas_inesperadas: ['count==0'] },
};

export function setup() {
  const contas = {};
  administrar('GET', '/api/v1/admin/conferencia').produtos.forEach((p) => { contas[p.produtoId] = p.reservado + p.vendido; });
  const lista = produtos().map((p) => p.id);
  lista.forEach((id) => administrar('PUT', `/api/v1/admin/estoque/${id}`, { inicial: (contas[id] || 0) + 100000 }));
  return lista;
}

export function visitante() { navegar(); }

export function comprador(lista) {
  comprar([{ id: lista[Math.floor(Math.random() * lista.length)], quantidade: 1 }, { id: lista[Math.floor(Math.random() * lista.length)], quantidade: 1 }]);
}

export function teardown() {
  if (!administrar('GET', '/api/v1/admin/conferencia').certo) throw new Error('a conta do estoque não fecha');
}
