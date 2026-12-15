import assert from 'node:assert/strict';
import test from 'node:test';
import { backend, listen, request } from '../test-support.mjs';
import { createReleaseRouter } from './release-router.mjs';

test.skip('publishes the healthy target through the stable course URL', async t => {
  const blue = await backend(t, 'blue');
  const router = createReleaseRouter();
  const port = await listen(t, router.handle);
  await router.promote(blue.target);
  const result = await request(port);
  assert.equal(result.status, 200);
  assert.deepEqual(await result.json(), [{ id: 1, title: 'blue' }]);
});

test.skip('keeps the previous release when a candidate has the wrong course title', async t => {
  const blue = await backend(t, 'blue');
  const green = await backend(t, 'green');
  const router = createReleaseRouter();
  await router.promote(blue.target);
  green.state.title = 'wrong-build';
  await assert.rejects(router.promote(green.target), /smoke check/);
  assert.deepEqual(router.status(), { active: blue.target, previous: null });
});
