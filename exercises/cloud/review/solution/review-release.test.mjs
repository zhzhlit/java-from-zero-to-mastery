import assert from 'node:assert/strict';
import test from 'node:test';
import { request } from '../../deploy/test-support.mjs';
import { failAfterPreflight, scenario } from '../test-support.mjs';
import { reviewRelease } from './review-release.mjs';

async function assertEntry(port, title) {
  const response = await request(port);
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), [{ id: 1, title }]);
}

test('CI failure prevents candidate requests and evidence excludes raw outputs', async t => {
  const { options, green } = await scenario(t);
  options.needs['verify-containers'] = { result: 'skipped', outputs: { private: 'demo-value' } };
  delete options.needs['verify-docs'];
  let contacted = false;
  green.state.beforeReadiness = () => { contacted = true; };

  const report = await reviewRelease(options);
  assert.equal(report.outcome, 'gate-blocked');
  assert.equal(report.ci.jobs['verify-containers'], 'skipped');
  assert.equal(report.ci.jobs['verify-docs'], 'missing');
  assert.equal(report.preflight, 'not-run');
  assert.equal(report.rollback, 'not-run');
  assert.equal(contacted, false);
  assert.doesNotMatch(JSON.stringify(report), /demo-value|outputs/);
  await assertEntry(options.entryPort, 'blue');
});

test('malformed CI input and absent baseline cannot trigger promotion', async t => {
  const { options, green } = await scenario(t, { promoteBaseline: false });
  let contacted = false;
  green.state.beforeReadiness = () => { contacted = true; };
  const blocked = await reviewRelease({ ...options, needs: null });
  assert.equal(blocked.outcome, 'gate-blocked');
  assert.equal(blocked.ci, null);
  assert.equal((await reviewRelease(options)).outcome, 'no-baseline');
  assert.equal(contacted, false);
});

test('preflight rejection does not move traffic or try a rollback', async t => {
  const { options, green } = await scenario(t);
  green.state.readiness = 'DOWN';
  const report = await reviewRelease(options);
  assert.equal(report.outcome, 'promotion-rejected');
  assert.equal(report.preflight, 'failed');
  assert.equal(report.smoke, 'not-run');
  assert.equal(report.rollback, 'not-run');
  await assertEntry(options.entryPort, 'blue');
});

test('direct backends or identical release markers cannot be used as routed evidence', async t => {
  const { options, blue, green } = await scenario(t);
  let contacted = false;
  green.state.beforeReadiness = () => { contacted = true; };
  for (const override of [
    { entryPort: green.target.port },
    { entryPort: blue.target.port },
    { candidate: { ...green.target, title: blue.target.title } }
  ]) {
    const report = await reviewRelease({ ...options, ...override });
    assert.equal(report.outcome, 'invalid-topology');
    assert.equal(report.preflight, 'not-run');
  }
  assert.equal(contacted, false);
  await assertEntry(options.entryPort, 'blue');
});

test('healthy promotion is followed by successful verification of the stable entry', async t => {
  const { options } = await scenario(t);
  const report = await reviewRelease(options);
  assert.equal(report.outcome, 'released');
  assert.equal(report.preflight, 'passed');
  assert.equal(report.smoke, 'passed');
  assert.equal(report.rollback, 'not-run');
  await assertEntry(options.entryPort, 'green');
});

test('a routed smoke failure rolls back and verifies the previous release', async t => {
  const { options, green } = await scenario(t);
  failAfterPreflight(green);

  const report = await reviewRelease(options);
  assert.equal(report.outcome, 'rolled-back');
  assert.equal(report.preflight, 'passed');
  assert.equal(report.smoke, 'failed');
  assert.equal(report.rollback, 'passed');
  assert.equal(report.rollbackSmoke, 'passed');
  await assertEntry(options.entryPort, 'blue');
  t.diagnostic(JSON.stringify(report));
});

test('an unhealthy rollback target is reported without claiming recovery', async t => {
  const { options, blue, green } = await scenario(t);
  blue.state.readiness = 'DOWN';
  failAfterPreflight(green);
  const report = await reviewRelease(options);
  assert.equal(report.outcome, 'rollback-failed');
  assert.equal(report.rollback, 'failed');
  assert.equal(report.rollbackSmoke, 'not-run');
  assert.deepEqual(options.router.status().active, green.target);
  await assertEntry(options.entryPort, 'unexpected-course');
});

test('switching back is not recovery when the routed smoke still fails', async t => {
  const { options, blue, green } = await scenario(t);
  failAfterPreflight(green);
  failAfterPreflight(blue);
  const report = await reviewRelease(options);
  assert.equal(report.outcome, 'rollback-unverified');
  assert.equal(report.rollback, 'passed');
  assert.equal(report.rollbackSmoke, 'failed');
  assert.deepEqual(options.router.status().active, blue.target);
  await assertEntry(options.entryPort, 'unexpected-course');
});
