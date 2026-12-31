import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { test } from 'node:test';
import { REQUIRED_JOBS } from './require-success.mjs';
import { createEvidence } from './write-evidence.mjs';

test.skip('evidence contains only required job IDs and approved states', () => {
  const needs = Object.fromEntries(REQUIRED_JOBS.map((id, index) => [id, {
    result: ['success', 'failure', 'cancelled', 'skipped', 'success'][index], outputs: { token: 'secret-token' }
  }]));
  needs.extra = { result: 'failure', token: 'another-secret' };
  const report = createEvidence(needs);
  assert.deepEqual(report, { schemaVersion: 1, jobs: {
    'verify-java': 'success', 'verify-docs': 'failure',
    'verify-containers': 'cancelled', 'verify-delivery': 'skipped', 'verify-catalog-delivery': 'success'
  } });
  assert.doesNotMatch(JSON.stringify(report), /secret|outputs|extra/);
});

test.skip('missing and malformed results are explicit without copying raw values', () => {
  const report = createEvidence({ 'verify-java': { result: 'secret-token' }, 'verify-docs': null });
  assert.deepEqual(report.jobs, {
    'verify-java': 'invalid', 'verify-docs': 'invalid',
    'verify-containers': 'missing', 'verify-delivery': 'missing', 'verify-catalog-delivery': 'missing'
  });
  assert.doesNotMatch(JSON.stringify(report), /secret-token/);
  assert.equal(createEvidence(Object.create({ 'verify-java': { result: 'success' } })).jobs['verify-java'], 'missing');
});

test.skip('invalid root inputs fail instead of manufacturing a successful report', () => {
  for (const value of [null, [], 'success', true]) assert.throws(() => createEvidence(value));
});

test.skip('CLI writes bounded evidence for failures and sanitized evidence for bad JSON', () => {
  const cwd = mkdtempSync(join(tmpdir(), 'java-mastery-ci-evidence-'));
  try {
    const run = input => spawnSync(process.execPath, [fileURLToPath(new URL('./write-evidence.mjs', import.meta.url))], {
      cwd, env: { ...process.env, NEEDS_JSON: input }, encoding: 'utf8'
    });
    assert.equal(run(JSON.stringify({ 'verify-java': { result: 'failure' } })).status, 0);
    const target = join(cwd, 'target/ci-evidence/ci-results.json');
    assert.equal(JSON.parse(readFileSync(target, 'utf8')).jobs['verify-java'], 'failure');
    assert.equal(run('not-json-secret-token').status, 1);
    assert.deepEqual(JSON.parse(readFileSync(target, 'utf8')), { schemaVersion: 1, error: 'Invalid CI needs input' });
    assert.doesNotMatch(readFileSync(target, 'utf8'), /secret-token/);
  } finally {
    rmSync(cwd, { recursive: true, force: true });
  }
});
