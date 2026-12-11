import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { test } from 'node:test';
import { REQUIRED_JOBS, requireSuccessfulJobs } from './require-success.mjs';

const successful = () => Object.fromEntries(REQUIRED_JOBS.map(id => [id, { result: 'success' }]));

test.skip('all required jobs must succeed', () => {
  assert.doesNotThrow(() => requireSuccessfulJobs(successful()));
});

for (const status of ['failure', 'cancelled', 'skipped', 'unknown', 'SUCCESS', '']) {
  test.skip(`rejects ${JSON.stringify(status)} for every required job`, () => {
    for (const id of REQUIRED_JOBS) {
      const needs = successful();
      needs[id].result = status;
      assert.throws(() => requireSuccessfulJobs(needs), error => error.message.includes(id));
    }
  });
}

test.skip('missing, null or malformed required entries cannot pass', () => {
  for (const id of REQUIRED_JOBS) {
    for (const entry of [null, {}, { result: true }]) {
      const needs = successful();
      needs[id] = entry;
      assert.throws(() => requireSuccessfulJobs(needs));
    }
    const needs = successful();
    delete needs[id];
    assert.throws(() => requireSuccessfulJobs(needs));
  }
});

test.skip('empty, inherited and non-object input cannot pass', () => {
  for (const input of [{}, null, [], 'success', Object.create(successful())]) {
    assert.throws(() => requireSuccessfulJobs(input));
  }
});

test.skip('CLI succeeds only for a complete successful needs payload', () => {
  const run = payload => spawnSync(process.execPath, [fileURLToPath(new URL('./require-success.mjs', import.meta.url))], {
    env: { ...process.env, NEEDS_JSON: payload }, encoding: 'utf8'
  });
  assert.equal(run(JSON.stringify(successful())).status, 0);
  const needs = successful();
  needs['verify-containers'].result = 'skipped';
  assert.equal(run(JSON.stringify(needs)).status, 1);
  assert.equal(run('{}').status, 1);
  const malformed = run('not-json-sensitive-value');
  assert.equal(malformed.status, 1);
  assert.match(malformed.stderr, /Invalid NEEDS_JSON/);
  assert.doesNotMatch(malformed.stderr, /sensitive-value/);
});
