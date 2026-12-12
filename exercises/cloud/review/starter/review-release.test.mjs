import assert from 'node:assert/strict';
import test from 'node:test';
import { failAfterPreflight, scenario } from '../test-support.mjs';
import { reviewRelease } from './review-release.mjs';

test.skip('skipped CI jobs prevent reaching the release checks', async t => {
  const { options, blue } = await scenario(t);
  options.needs['verify-containers'].result = 'skipped';
  const report = await reviewRelease(options);
  assert.equal(report.outcome, 'gate-blocked');
  assert.equal(report.preflight, 'not-run');
  assert.deepEqual(options.router.status().active, blue.target);
});

test.skip('a post-cutover failure is followed by a verified rollback', async t => {
  const { options, blue, green } = await scenario(t);
  failAfterPreflight(green);
  const report = await reviewRelease(options);
  assert.equal(report.outcome, 'rolled-back');
  assert.equal(report.smoke, 'failed');
  assert.equal(report.rollback, 'passed');
  assert.equal(report.rollbackSmoke, 'passed');
  assert.deepEqual(options.router.status().active, blue.target);
});
