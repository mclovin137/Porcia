import assert from 'node:assert/strict';
import { afterEach, test } from 'node:test';
import worker, { origem } from './index.js';

const env = { CATALOGO: 'https://catalogo.test', PEDIDOS: 'https://pedidos.test', ASSETS: { fetch: async () => new Response('página') } };
const original = globalThis.fetch;
afterEach(() => { globalThis.fetch = original; });

const chamar = (caminho, opcoes) => worker.fetch(new Request(`https://loja.test${caminho}`, opcoes), env);

test('cada rota vai para o serviço certo e o resto não passa', () => {
  assert.equal(origem('/api/produtos/3', env), env.CATALOGO);
  assert.equal(origem('/api/carrinho/itens/3', env), env.PEDIDOS);
  for (const fechado of ['/api/admin/produtos', '/api/admin/conferencia', '/interno/eventos', '/api/produtos/../admin', '/api/pedidosx']) {
    assert.equal(origem(fechado, env), null, fechado);
  }
});

test('repassa só o necessário e devolve o cookie', async () => {
  let visto;
  globalThis.fetch = async (url, opcoes) => {
    visto = { url: String(url), opcoes };
    return new Response('{}', { status: 201, headers: { 'Set-Cookie': 'porcia_sessao=a; Path=/api', 'X-Interno': 'x' } });
  };
  const r = await chamar('/api/pedidos', { method: 'POST', body: '{}', headers: { 'Idempotency-Key': 'chave-1234', Authorization: 'Bearer x', Origin: 'https://loja.test' } });
  assert.equal(r.status, 201);
  assert.equal(visto.url, 'https://pedidos.test/api/pedidos');
  assert.equal(visto.opcoes.headers.get('idempotency-key'), 'chave-1234');
  assert.equal(visto.opcoes.headers.get('authorization'), null);
  assert.match(r.headers.get('set-cookie'), /porcia_sessao/);
  assert.equal(r.headers.get('x-interno'), null);
});

test('recusa compra vinda de outra página', async () => {
  globalThis.fetch = async () => assert.fail('não deveria chegar à API');
  assert.equal((await chamar('/api/pedidos', { method: 'POST', body: '{}', headers: { Origin: 'https://mal.test' } })).status, 403);
  assert.equal((await chamar('/api/admin/produtos')).status, 404);
});

test('serviço dormindo vira 503, que a página sabe esperar', async () => {
  globalThis.fetch = async () => { throw new Error('tempo esgotado'); };
  const r = await chamar('/api/produtos');
  assert.equal(r.status, 503);
  assert.equal((await r.json()).codigo, 'ACORDANDO');
});

test('o que não é API vem dos arquivos', async () => {
  assert.equal(await (await chamar('/')).text(), 'página');
});
