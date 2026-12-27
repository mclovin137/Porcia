import assert from 'node:assert/strict';
import { afterEach, test } from 'node:test';
import worker, { marcaDoVisitante, origem, rede } from './index.js';

const livre = { limit: async () => ({ success: true }) };
const env = { SEGREDO_DA_BORDA: 'segredo-da-borda-de-teste', SEGREDO_DO_VISITANTE: 'segredo-do-visitante-de-teste', LIMITE_DE_COMPRAS: livre, LIMITE_DE_ESCRITAS: livre, CATALOGO: 'https://catalogo.test', PEDIDOS: 'https://pedidos.test', ASSETS: { fetch: async () => new Response('página') } };
const original = globalThis.fetch;
afterEach(() => { globalThis.fetch = original; });

const chamar = (caminho, opcoes) => worker.fetch(new Request(`https://loja.test${caminho}`, opcoes), env);

test('cada rota vai para o serviço certo e o resto não passa', () => {
  assert.equal(origem('/api/v1/produtos/3', env), env.CATALOGO);
  assert.equal(origem('/api/v1/carrinho/itens/3', env), env.PEDIDOS);
  for (const fechado of ['/api/v1/admin/produtos', '/api/v1/admin/conferencia', '/interno/eventos', '/api/v1/produtos/../admin', '/api/v1/pedidosx', '/api/produtos', '/api/pedidos']) {
    assert.equal(origem(fechado, env), null, fechado);
  }
});

test('repassa só o necessário e devolve o cookie', async () => {
  let visto;
  globalThis.fetch = async (url, opcoes) => {
    visto = { url: String(url), opcoes };
    return new Response('{}', { status: 201, headers: { 'Set-Cookie': 'porcia_sessao=a; Path=/api', 'X-Interno': 'x' } });
  };
  const r = await chamar('/api/v1/pedidos', { method: 'POST', body: '{}', headers: { 'Idempotency-Key': 'chave-1234', Authorization: 'Bearer x', Origin: 'https://loja.test' } });
  assert.equal(r.status, 201);
  assert.equal(visto.url, 'https://pedidos.test/api/v1/pedidos');
  assert.equal(visto.opcoes.headers.get('idempotency-key'), 'chave-1234');
  assert.equal(visto.opcoes.headers.get('authorization'), null);
  assert.equal(visto.opcoes.headers.get('x-porcia-borda'), 'Bearer segredo-da-borda-de-teste');
  assert.match(r.headers.get('set-cookie'), /porcia_sessao/);
  assert.equal(r.headers.get('x-interno'), null);
});

test('recusa compra vinda de outra página', async () => {
  globalThis.fetch = async () => assert.fail('não deveria chegar à API');
  assert.equal((await chamar('/api/v1/pedidos', { method: 'POST', body: '{}', headers: { Origin: 'https://mal.test' } })).status, 403);
  assert.equal((await chamar('/api/v1/admin/produtos')).status, 404);
});

test('serviço dormindo vira 503, que a página sabe esperar', async () => {
  globalThis.fetch = async () => { throw new Error('tempo esgotado'); };
  const r = await chamar('/api/v1/produtos');
  assert.equal(r.status, 503);
  assert.equal((await r.json()).codigo, 'ACORDANDO');
});

test('o que não é API vem dos arquivos', async () => {
  assert.equal(await (await chamar('/')).text(), 'página');
});

test('a compra passa do limite por endereço, e outro endereço continua', async () => {
  const usos = new Map();
  const contar = { limit: async ({ key }) => { usos.set(key, (usos.get(key) ?? 0) + 1); return { success: usos.get(key) <= 2 }; } };
  globalThis.fetch = async () => new Response('{}', { status: 201 });
  const comprar = (ip) => worker.fetch(new Request('https://loja.test/api/v1/pedidos', { method: 'POST', body: '{}', headers: { 'CF-Connecting-IP': ip } }), { ...env, LIMITE_DE_COMPRAS: contar });
  assert.deepEqual([(await comprar('1.1.1.1')).status, (await comprar('1.1.1.1')).status, (await comprar('1.1.1.1')).status], [201, 201, 429]);
  assert.equal((await comprar('2.2.2.2')).status, 201);
});

test('a configuração não traz endereço fixo de serviço', async () => {
  const { readFile } = await import('node:fs/promises');
  for (const arquivo of ['../wrangler.jsonc', '../../render.yaml']) {
    assert.doesNotMatch(await readFile(new URL(arquivo, import.meta.url), 'utf8'), /https:\/\/[a-z-]+\.onrender\.com/, arquivo);
  }
});

test('endereços IPv6 da mesma rede dividem a conta', () => {
  assert.equal(rede('2001:db8:1:2::1'), rede('2001:0DB8:1:2:ffff:1:2:3'));
  assert.equal(rede('2001:db8::1'), '2001:db8:0:0');
  assert.notEqual(rede('2001:db8:1:2::1'), rede('2001:db8:1:3::1'));
  assert.equal(rede('203.0.113.7'), '203.0.113.7');
});

test('a compra leva uma marca da rede, nunca o endereço, e o visitante não escolhe a própria marca', async () => {
  const marcas = [];
  globalThis.fetch = async (_, opcoes) => { marcas.push([...opcoes.headers]); return new Response('{}'); };
  const comprar = (ip) => chamar('/api/v1/pedidos', { method: 'POST', body: '{}', headers: { 'CF-Connecting-IP': ip, 'X-Porcia-Visitante': 'f'.repeat(64) } });
  for (const ip of ['2001:db8:1:2::1', '2001:db8:1:2::9', '203.0.113.7']) await comprar(ip);
  const [a, b, c] = marcas.map((m) => new Map(m).get('x-porcia-visitante'));
  assert.match(a, /^[0-9a-f]{64}$/);
  assert.equal(a, b);
  assert.notEqual(a, c);
  assert.notEqual(a, 'f'.repeat(64));
  assert.notEqual(c, await marcaDoVisitante('203.0.113.7', 'outro segredo'));
  assert.doesNotMatch(JSON.stringify(marcas), /203\.0\.113\.7|2001:db8/);
});

test('redes /64 do mesmo contrato têm marcas diferentes e a mesma vizinhança, que também conta as compras', async () => {
  const idas = [];
  const chaves = [];
  globalThis.fetch = async (_, opcoes) => { idas.push(opcoes.headers); return new Response('{}'); };
  const contar = { limit: async ({ key }) => { chaves.push(key); return { success: true }; } };
  for (const ip of ['2001:db8:1:2::1', '2001:db8:1:3::1', '2001:db8:2:2::1']) {
    await worker.fetch(new Request('https://loja.test/api/v1/pedidos', { method: 'POST', body: '{}', headers: { 'CF-Connecting-IP': ip } }), { ...env, LIMITE_DE_COMPRAS: contar });
  }
  const [a, b, c] = idas.map((h) => [h.get('x-porcia-visitante'), h.get('x-porcia-vizinhanca')]);
  assert.notEqual(a[0], b[0]);
  assert.equal(a[1], b[1]);
  assert.notEqual(a[1], c[1]);
  assert.deepEqual(chaves, ['2001:db8:1', '2001:db8:1', '2001:db8:2']);
});

test('sem um segredo próprio do visitante a loja não vende', async () => {
  globalThis.fetch = async () => assert.fail('não deveria chegar a pedidos');
  for (const errado of [undefined, '', env.SEGREDO_DA_BORDA]) {
    const r = await worker.fetch(new Request('https://loja.test/api/v1/pedidos', { method: 'POST', body: '{}' }), { ...env, SEGREDO_DO_VISITANTE: errado });
    assert.equal(r.status, 500);
  }
});
