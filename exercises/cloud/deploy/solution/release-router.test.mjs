import assert from 'node:assert/strict';
import test from 'node:test';
import { backend, listen, request } from '../test-support.mjs';
import { createReleaseRouter } from './release-router.mjs';

async function environment(t, options) {
  const blue = await backend(t, 'blue');
  const green = await backend(t, 'green');
  const router = createReleaseRouter(options);
  const port = await listen(t, router.handle);
  return { blue, green, router, port };
}

async function servedTitle(port) {
  const response = await request(port);
  assert.equal(response.status, 200);
  return (await response.json())[0].title;
}

test('public route switches only to a checked candidate, then back to the previous release', async t => {
  const { blue, green, router, port } = await environment(t);
  const unavailable = await request(port);
  assert.equal(unavailable.status, 503);
  await unavailable.json();
  await assert.rejects(router.rollback(), /No previous release/);
  await router.promote(blue.target);
  assert.equal(await servedTitle(port), 'blue');
  await router.promote(green.target);
  assert.equal(await servedTitle(port), 'green');
  assert.deepEqual(await router.rollback(), { active: blue.target, previous: green.target });
  assert.equal(await servedTitle(port), 'blue');
});

test('readiness or business failures preserve the active release and rollback point', async t => {
  const { blue, green, router, port } = await environment(t);
  await router.promote(blue.target);
  green.state.readiness = 'OUT_OF_SERVICE';
  await assert.rejects(router.promote(green.target), /HTTP 503/);
  green.state.readiness = 'UP';
  green.state.title = 'wrong-build';
  await assert.rejects(router.promote(green.target), /smoke check/);
  assert.deepEqual(router.status(), { active: blue.target, previous: null });
  assert.equal(await servedTitle(port), 'blue');
});

test('does not roll back to an unhealthy old release or mutate state on bad configuration', async t => {
  const { blue, green, router, port } = await environment(t);
  await router.promote(blue.target);
  await router.promote(green.target);
  blue.state.readiness = 'DOWN';
  await assert.rejects(router.rollback(), /HTTP 503/);
  await assert.rejects(router.promote({ port: '8080', title: 'blue' }), /loopback port/);
  await assert.rejects(router.promote(green.target), /active port/);
  assert.deepEqual(router.status(), { active: green.target, previous: blue.target });
  assert.equal(await servedTitle(port), 'green');
});

test('bounds a slow check and rejects overlapping transitions', async t => {
  const { blue, green, router, port } = await environment(t, { timeoutMs: 500 });
  await router.promote(blue.target);
  const stalled = Promise.withResolvers();
  green.state.beforeCourses = () => stalled.promise;
  try {
    const promotion = router.promote(green.target);
    await assert.rejects(router.rollback(), /already in progress/);
    await assert.rejects(promotion, { name: 'TimeoutError' });
    assert.equal(await servedTitle(port), 'blue');
  } finally {
    stalled.resolve();
  }
});

test('keeps in-flight traffic on its original release and only serves the course route', async t => {
  const { blue, green, router, port } = await environment(t, { timeoutMs: 5000 });
  await router.promote(blue.target);
  const arrived = Promise.withResolvers();
  const finish = Promise.withResolvers();
  blue.state.beforeCourses = () => {
    arrived.resolve();
    return finish.promise;
  };
  const oldRequest = servedTitle(port);
  try {
    await Promise.race([arrived.promise, oldRequest.then(() => assert.fail('Expected a held request'))]);
    await router.promote(green.target);
    assert.equal(await servedTitle(port), 'green');
    const blocked = await request(port, '/actuator/health/readiness');
    assert.equal(blocked.status, 404);
    await blocked.json();
    const post = await request(port, '/api/courses', 'POST');
    assert.equal(post.status, 404);
    await post.json();
  } finally {
    finish.resolve();
    assert.equal(await oldRequest, 'blue');
  }
});
