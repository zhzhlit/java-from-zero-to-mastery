import assert from 'node:assert/strict';
import test from 'node:test';
import { api } from '../src/solution/api.ts';
import { api as starter } from '../src/starter/api.ts';

async function checkPage(t, client) {
  const expected = { items: [], page: 3, size: 10, total: 12 };
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(expected));
  assert.deepEqual(await client.page(3, 10, new AbortController().signal), expected);
  assert.equal(fetch.mock.calls[0].arguments[0], '/api/courses/catalog/pages?page=3&size=10');
}

test('catalog requests a bounded page and preserves its total', t => checkPage(t, api));
test.skip('starter: implement pagination', t => checkPage(t, starter));

async function checkSearch(t, client) {
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json({ items: [] }));
  await client.page(2, 1, new AbortController().signal, 'Java & 核心', true);
  const query = new URL(fetch.mock.calls[0].arguments[0], 'http://localhost').searchParams;
  assert.deepEqual(Object.fromEntries(query), { page: '2', size: '1', q: 'Java & 核心', order: 'DESC' });
}

test('search retains keyword and sort across pages', t => checkSearch(t, api));
test.skip('starter: implement course search', t => checkSearch(t, starter));

function checkCompletion(t, client) {
  const fetch = t.mock.method(globalThis, 'fetch', async () => new Response(null, { status: 204 }));
  return client.setCompletion('JAVA CORE', 'io/time', false, 'write-token').then(() => {
    assert.equal(fetch.mock.callCount(), 1);
    const [url, options] = fetch.mock.calls[0].arguments;
    assert.equal(url, '/api/courses/JAVA%20CORE/lessons/io%2Ftime/progress');
    assert.equal(options.headers['X-CSRF-TOKEN'], 'write-token');
    assert.equal(options.method, 'PUT');
    assert.deepEqual(JSON.parse(options.body), { completed: false });
  });
}

test('completion encodes identifiers and accepts an empty 204', t => checkCompletion(t, api));
test.skip('starter: implement completion', t => checkCompletion(t, starter));

test('progress reads the current course and propagates cancellation', async t => {
  const request = new AbortController();
  const expected = { courseCode: 'JAVA-CORE', completionPercent: 33 };
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(expected));
  assert.deepEqual(await api.progress('JAVA-CORE', request.signal), expected);
  const [url, options] = fetch.mock.calls[0].arguments;
  assert.equal(url, '/api/courses/JAVA-CORE/progress');
  assert.equal(options.cache, 'no-store');
  request.abort();
  assert.equal(options.signal.aborted, true);
});

test('missing course and unconfirmed writes fail instead of reporting success', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => new Response(null, { status: 404 }));
  await assert.rejects(api.detail('UNKNOWN', new AbortController().signal), /找不到课程/);
  fetch.mock.mockImplementation(async () => new Response(null, { status: 200 }));
  await assert.rejects(api.setCompletion('JAVA-CORE', 'core-oop', true, 'token'), /未被确认/);
});

async function checkSession(t, client) {
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json({ csrf: 'guest' }));
  const session = await client.session();
  fetch.mock.mockImplementation(async () => new Response(null, { status: 204 }));
  await client.login('alice', 'a&b', session.csrf);
  const [url, login] = fetch.mock.calls[1].arguments;
  assert.equal(url, '/api/login');
  assert.equal(login.credentials, 'same-origin');
  assert.equal(login.body.get('password'), 'a&b');
  assert.equal(login.headers['X-CSRF-TOKEN'], 'guest');
  await client.logout('authenticated');
  assert.equal(fetch.mock.calls[2].arguments[1].headers['X-CSRF-TOKEN'], 'authenticated');
}

test('login and logout send session tokens', t => checkSession(t, api));
test.skip('starter: implement sessions', t => checkSession(t, starter));

async function checkStats(t, client) {
  const pending = { state: 'PENDING', attempts: 1, completedCount: null, completedMinutes: null };
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(pending));
  const controller = new AbortController();
  assert.deepEqual(await client.stats('JAVA CORE', controller.signal), pending);
  const [url, options] = fetch.mock.calls[0].arguments;
  assert.equal(url, '/api/courses/JAVA%20CORE/stats');
  assert.equal(options.cache, 'no-store');
  controller.abort();
  assert.equal(options.signal.aborted, true);
  fetch.mock.mockImplementation(async () => new Response(null, { status: 401 }));
  await assert.rejects(client.stats('JAVA-CORE', new AbortController().signal), /会话已失效/);
}

test('statistics keep pending values nullable and propagate cancellation and expiry', t => checkStats(t, api));
test.skip('starter: implement statistics', t => checkStats(t, starter));

async function checkNotices(t, client) {
  const items = [{ courseCode: 'JAVA-CORE', notifiedAt: '2026-07-01T10:30:00+08:00' }];
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(items));
  const controller = new AbortController();
  assert.deepEqual(await client.notices(controller.signal), items);
  const [url, options] = fetch.mock.calls[0].arguments;
  assert.equal(url, '/api/courses/catalog/notices');
  assert.equal(options.cache, 'no-store');
  controller.abort();
  assert.equal(options.signal.aborted, true);
  fetch.mock.mockImplementation(async () => new Response(null, { status: 401 }));
  await assert.rejects(client.notices(new AbortController().signal), /会话已失效/);
}

test('notices use the current session and support cancellation', t => checkNotices(t, api));
test.skip('starter: implement notices', t => checkNotices(t, starter));

async function checkRetry(t, client) {
  const fetch = t.mock.method(globalThis, 'fetch', async () => new Response(null, { status: 202 }));
  const controller = new AbortController();
  const send = () => client.retryStats('JAVA CORE', 'v+1', 'token', controller.signal);
  await send();
  const [url, options] = fetch.mock.calls[0].arguments;
  assert.equal(url, '/api/courses/JAVA%20CORE/stats/retry?revision=v%2B1');
  assert.equal(options.method, 'POST');
  assert.equal(options.headers['X-CSRF-TOKEN'], 'token');
  fetch.mock.mockImplementation(async () => new Response(null, { status: 409 }));
  await send();
  assert.equal(fetch.mock.callCount(), 2);
  fetch.mock.mockImplementation(async () => new Response(null, { status: 403 }));
  await assert.rejects(send(), /会话已失效/);
  fetch.mock.mockImplementation(async () => new Response(null, { status: 200 }));
  await assert.rejects(send(), /统计重试未确认/);
  controller.abort();
  assert.equal(options.signal.aborted, true);
}

test('retry posts one version with CSRF and lets the caller re-read on conflict', t => checkRetry(t, api));
test.skip('starter: implement statistics retry', t => checkRetry(t, starter));

async function checkAnswer(t, client) {
  const result = { found: false, text: '未找到', source: null };
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(result));
  const controller = new AbortController();
  assert.deepEqual(await client.answer('  数组 & +#  ', controller.signal), result);
  const [url, options] = fetch.mock.calls[0].arguments;
  const address = new URL(url, 'http://localhost');
  assert.equal(address.pathname, '/api/courses/catalog/answers');
  assert.deepEqual([...address.searchParams], [['q', '数组 & +#']]);
  assert.equal(options.cache, 'no-store');
  controller.abort();
  assert.equal(options.signal.aborted, true);
}

test('lesson query encodes text and propagates cancellation', t => checkAnswer(t, api));
test.skip('starter: implement lesson query', t => checkAnswer(t, starter));

async function checkExplanation(t, client) {
  const controller = new AbortController();
  const result = { evidence: { found: false, text: '未找到', source: null }, status: 'NOT_FOUND', explanation: null };
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(result));
  const send = () => client.explain('  数组 & +#  ', 'current', controller.signal);
  assert.deepEqual(await send(), result);
  const [url, init] = fetch.mock.calls[0].arguments;
  assert.equal(url, '/api/courses/catalog/explanations');
  assert.equal(init.method, 'POST');
  assert.equal(init.headers['X-CSRF-TOKEN'], 'current');
  assert.equal(init.headers['Content-Type'], 'text/plain;charset=UTF-8');
  assert.equal(init.body, '数组 & +#');
  controller.abort();
  assert.equal(init.signal.aborted, true);
  fetch.mock.mockImplementation(async () => new Response(null, { status: 403 }));
  await assert.rejects(send(), /会话已失效/);
}

test('explanation sends plain text with CSRF and supports cancellation', t => checkExplanation(t, api));
test.skip('starter: implement lesson explanation', t => checkExplanation(t, starter));
