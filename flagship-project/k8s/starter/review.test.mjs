import assert from 'node:assert/strict';
import test from 'node:test';
import { review } from './review.mjs';

const course = '/api/courses/JAVA-CORE';
const body = { code: 'JAVA-CORE', lessons: [{ id: 'a' }, { id: 'b' }, { id: 'c' }] };

function observe(overrides = {}) {
  const routes = {
    '/api/catalog/courses/JAVA-CORE': Response.json(body),
    [course]: Response.json(body),
    '/api/session': Response.json({ enabled: true, csrf: 'private-token' }),
    [course + '/progress']: new Response(null, { status: 401 }),
    ...overrides
  };
  return path => routes[path];
}

test.skip('reports only public evidence', async () => {
  assert.deepEqual(await review(observe()), {
    catalog: 200, web: 200, lessons: 3, loginEnabled: true, anonymousProgress: 401
  });
});

test.skip('a fallback or mismatched snapshot is not a live match', async () => {
  await assert.rejects(review(observe({ [course]: Response.json(body, {
    headers: { 'X-Catalog-Source': 'local-fallback' }
  }) })), /live catalog/);
  await assert.rejects(review(observe({ [course]: Response.json({ ...body, lessons: [] }) })), /mismatch/);
});

test.skip('rejects disabled login or exposed progress', async () => {
  await assert.rejects(review(observe({ '/api/session': Response.json({ enabled: false }) })), /Login/);
  await assert.rejects(review(observe({ [course + '/progress']: Response.json({}) })), /401/);
});
