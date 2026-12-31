import assert from 'node:assert/strict';
import { mkdtemp, rm, writeFile } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

const direct = '/api/catalog/courses/JAVA-CORE';
const web = '/api/courses/JAVA-CORE';
const progress = web + '/progress';
const conditional = tag => ({ headers: { 'If-None-Match': tag } });

async function assertCatalogVersion(sendRaw, expected, options) {
  const response = await sendRaw(direct, options);
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), expected);
  const tag = response.headers.get('etag');
  assert.ok(tag, 'The visible catalog version must have a validator');
  return tag;
}

async function assertUnchanged(sendRaw, tag) {
  const response = await sendRaw(direct, conditional(tag));
  assert.equal(response.status, 304);
  assert.equal(response.headers.get('etag'), tag);
  assert.equal(await response.text(), '');
}

export async function promoteCatalog({ checkCatalogUpgrade, stopCatalog, restartCatalog }, baseline, candidate) {
  const check = await checkCatalogUpgrade(baseline, candidate);
  if (check.code !== 0) return check;
  await stopCatalog();
  await restartCatalog({ snapshotFile: candidate });
  return check;
}

export async function reviewCatalogRollover({ original, send, sendRaw, stopCatalog, restartCatalog, checkCatalogUpgrade }) {
  const firstTag = await assertCatalogVersion(sendRaw, original.body);
  assert.deepEqual(await send(web), original);
  const progressWrite = await send(web + '/lessons/core-oop/progress', {
    method: 'PUT', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ completed: true })
  });
  assert.equal(progressWrite.status, 204);
  const saved = await send(progress);
  assert.equal(saved.status, 200);
  assert.deepEqual(saved.body.completedLessonIds, ['core-oop']);

  const dir = await mkdtemp(join(tmpdir(), 'java-mastery-catalog-'));
  try {
    const basics = await send('/api/catalog/courses/JAVA-BASICS');
    assert.equal(basics.status, 200);
    const baseline = join(dir, 'approved catalog.json');
    await writeFile(baseline, JSON.stringify([basics.body, original.body]), 'utf8');

    const second = { ...original.body, title: original.body.title + ' (updated)' };
    const incompatible = join(dir, 'incompatible catalog.json');
    await writeFile(incompatible, JSON.stringify([second]), 'utf8');
    const compatible = join(dir, 'updated catalog.json');
    await writeFile(compatible, JSON.stringify([basics.body, second]), 'utf8');

    // Keep Web and gateway alive so both changes exercise an already warm Web snapshot.
    let stops = 0;
    const release = {
      checkCatalogUpgrade,
      restartCatalog,
      stopCatalog: async () => {
        stops++;
        await stopCatalog();
        assert.equal((await send(web)).status, 503);
      }
    };
    const blocked = await promoteCatalog(release, baseline, incompatible);
    assert.equal(blocked.code, 4, blocked.stderr);
    assert.equal(blocked.stderr.trim(), 'Removed course: JAVA-BASICS');
    assert.equal(stops, 0);
    await assertUnchanged(sendRaw, firstTag);
    assert.deepEqual(await send('/api/catalog/courses/JAVA-BASICS'), basics);
    assert.deepEqual(await send(progress), saved);

    const approved = await promoteCatalog(release, baseline, compatible);
    assert.equal(approved.code, 0, approved.stderr);
    assert.equal(approved.stdout.trim(), 'Compatible catalog courses: 2');
    assert.equal(stops, 1);

    const secondTag = await assertCatalogVersion(sendRaw, second, conditional(firstTag));
    assert.notEqual(secondTag, firstTag);
    assert.deepEqual(await send(web), { status: 200, body: second });
    assert.deepEqual(await send('/api/catalog/courses/JAVA-BASICS'), basics);
    await assertUnchanged(sendRaw, secondTag);
    assert.deepEqual(await send(progress), saved);

    await stopCatalog();
    await restartCatalog();

    const restoredTag = await assertCatalogVersion(sendRaw, original.body, conditional(secondTag));
    assert.equal(restoredTag, firstTag);
    assert.deepEqual(await send(web), original);
    await assertUnchanged(sendRaw, restoredTag);
    assert.deepEqual(await send(progress), saved);
  } finally {
    await rm(dir, { recursive: true, force: true });
  }
}
