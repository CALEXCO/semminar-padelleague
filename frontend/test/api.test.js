import assert from 'node:assert/strict';
import { afterEach, test } from 'node:test';
import { ApiError, collection } from '../public/api.js';

const originalFetch = globalThis.fetch;
afterEach(() => { globalThis.fetch = originalFetch; });

function stub(response) {
  const calls = [];
  globalThis.fetch = async (url, options) => {
    calls.push({ url, ...options });
    if (response instanceof Error) throw response;
    return response;
  };
  return calls;
}

const json = (status, body) => new Response(JSON.stringify(body), { status });
const users = collection('users');

test('sends the right requests', async () => {
  const calls = stub(null);
  const run = async (action) => {
    globalThis.fetch = async (url, options) => { calls.push({ url, ...options }); return json(200, {}); };
    await action();
    return calls.pop();
  };
  assert.deepEqual([(await run(() => users.list())).url], ['/api/users']);
  assert.equal((await run(() => users.get(3))).url, '/api/users/3');
  const created = await run(() => users.save(undefined, { name: 'Ana' }));
  assert.deepEqual([created.method, created.url, created.body, created.headers['Content-Type']],
    ['POST', '/api/users', '{"name":"Ana"}', 'application/json']);
  const updated = await run(() => users.save(3, { name: 'Eva' }));
  assert.deepEqual([updated.method, updated.url], ['PUT', '/api/users/3']);
  const removed = await run(() => users.remove(3));
  assert.deepEqual([removed.method, removed.url, removed.body], ['DELETE', '/api/users/3', undefined]);
});

test('returns data, and null for 204', async () => {
  stub(json(200, [{ id: 1 }]));
  assert.deepEqual(await users.list(), [{ id: 1 }]);
  stub(new Response(null, { status: 204 }));
  assert.equal(await users.remove(1), null);
});

test('reports API errors with details', async () => {
  stub(json(400, { message: 'Invalid request', details: ['name must not be blank'] }));
  await assert.rejects(users.save(undefined, {}), (error) => error instanceof ApiError && error.status === 400
    && error.message === 'Invalid request' && error.details[0] === 'name must not be blank');
  stub(json(409, { message: 'Conflict' }));
  await assert.rejects(users.remove(1), (error) => error.status === 409 && error.details.length === 0);
  stub(json(500, null));
  await assert.rejects(users.list(), { message: 'The request failed.' });
});

test('reports non-JSON responses, whatever their status', async () => {
  for (const status of [200, 502]) {
    stub(new Response('<html>', { status }));
    await assert.rejects(users.list(), (error) => error instanceof ApiError && error.status === status);
  }
});

test('reports network failures', async () => {
  stub(new TypeError('network'));
  await assert.rejects(users.list(), (error) => error instanceof ApiError && error.status === 0);
});
