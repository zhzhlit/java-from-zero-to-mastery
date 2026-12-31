import assert from 'node:assert/strict';

const detail = '/api/courses/JAVA-CORE';
const direct = '/api/catalog/courses/JAVA-CORE';
const progress = detail + '/progress';

export async function reviewCatalogValidators({ original, sendRaw }) {
  const initial = await sendRaw(direct);
  assert.equal(initial.status, 200);
  const tag = initial.headers.get('etag');
  assert.ok(tag, 'public catalog response must expose its tag');
  assert.deepEqual(await initial.json(), original.body);

  const conditional = { headers: { 'If-None-Match': tag } };
  const unchanged = await sendRaw(direct, conditional);
  assert.equal(unchanged.status, 304);
  assert.equal(unchanged.headers.get('etag'), tag);
  assert.equal(await unchanged.text(), '');

  const web = await sendRaw(detail, conditional);
  assert.equal(web.status, 200);
  assert.equal(web.headers.get('etag'), null);
  assert.deepEqual(await web.json(), original.body);
}

export async function reviewSplit({ original, send, stopCatalog, restartCatalog }) {
  assert.equal(original.status, 200);
  assert.equal(original.body.code, 'JAVA-CORE');
  assert.ok(original.body.lessons.some(lesson => lesson.id === 'core-oop'));
  assert.deepEqual(await send(detail), original);
  assert.deepEqual(await send(direct), original);
  assert.deepEqual((await send(progress)).body.completedLessonIds, []);

  await stopCatalog();
  assert.equal((await send(direct)).status, 502);
  assert.equal((await send(detail)).status, 503);
  const update = await send(detail + '/lessons/core-oop/progress', {
    method: 'PUT', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ completed: true })
  });
  assert.equal(update.status, 204);
  const saved = await send(progress);
  assert.equal(saved.status, 200);
  assert.deepEqual(saved.body.completedLessonIds, ['core-oop']);

  await restartCatalog();
  assert.deepEqual(await send(detail), original);
  assert.deepEqual(await send(direct), original);
  assert.deepEqual(await send(progress), saved);
}
