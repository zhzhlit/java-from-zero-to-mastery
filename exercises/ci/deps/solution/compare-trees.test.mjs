import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';
import { compareTrees } from './compare-trees.mjs';

const dep = (artifactId, fields = {}) => ({
  groupId: 'example', artifactId, type: 'jar', version: '1.0',
  scope: 'compile', classifier: '', optional: 'false', ...fields
});
const project = (...children) => dep('app', { scope: '', children });

test('compares selected versions and records which dependency introduced them', () => {
  const baseline = project(dep('runtime', { children: [dep('driver')] }));
  const candidate = project(dep('runtime', { children: [dep('driver', { version: '2.0' })] }));
  assert.deepEqual(compareTrees(baseline, candidate), {
    project: 'example:app:jar',
    changes: [{
      coordinate: 'example:driver:jar',
      before: { version: '1.0', occurrences: [{
        scope: 'compile', optional: false, direct: false, parents: ['example:runtime:jar']
      }] },
      after: { version: '2.0', occurrences: [{
        scope: 'compile', optional: false, direct: false, parents: ['example:runtime:jar']
      }] }
    }]
  });
});

test('reports additions and removals without confusing classifiers', () => {
  const before = project(dep('driver'), dep('driver', { classifier: 'linux' }));
  const after = project(dep('driver'), dep('driver', { classifier: 'mac' }));
  const { changes } = compareTrees(before, after);
  assert.deepEqual(changes.map(({ coordinate, before, after }) => [coordinate, !!before, !!after]), [
    ['example:driver:jar:linux', true, false],
    ['example:driver:jar:mac', false, true]
  ]);
});

test('reports scope, optionality, and directness changes at the same version', () => {
  const baseline = project(dep('adapter', { children: [dep('driver', { scope: 'test' })] }));
  const candidate = project(dep('adapter'), dep('driver', { scope: 'runtime', optional: 'true' }));
  const [driver] = compareTrees(baseline, candidate).changes;
  assert.equal(driver.before.version, driver.after.version);
  assert.deepEqual(driver.after.occurrences, [{
    scope: 'runtime', optional: true, direct: true, parents: []
  }]);
});

test('does not treat reordering, repeated paths, or root version as dependency changes', () => {
  const left = dep('left', { children: [dep('driver')] });
  const right = dep('right', { children: [dep('driver')] });
  const baseline = project(left, right);
  const candidate = { ...project(right, left, left), version: '2.0' };
  assert.deepEqual(compareTrees(baseline, candidate).changes, []);
});

test('rejects incompatible or malformed trees instead of reporting an empty diff', () => {
  for (const bad of [null, {}, project(dep('bad', { children: {} })), project(dep('bad', { scope: '' }))]) {
    assert.throws(() => compareTrees(project(), bad), /Maven dependency node/);
  }
  assert.throws(() => compareTrees(project(), dep('other', { scope: '' })), /same Maven module/);
  const conflict = project(dep('driver'), dep('driver', { version: '2.0' }));
  assert.throws(() => compareTrees(project(), conflict), /without omitted nodes/);
});

test('CLI writes a report on success and exits nonzero for bad arguments or JSON', t => {
  const dir = mkdtempSync(join(tmpdir(), 'dependency-audit-'));
  t.after(() => rmSync(dir, { recursive: true, force: true }));
  const cli = fileURLToPath(new URL('./compare-trees.mjs', import.meta.url));
  const run = (...args) => spawnSync(process.execPath, [cli, ...args], { encoding: 'utf8' });
  const before = join(dir, 'before.json');
  const after = join(dir, 'after.json');
  writeFileSync(before, JSON.stringify(project(dep('driver'))));
  writeFileSync(after, JSON.stringify(project()));
  const success = run(before, after);
  assert.equal(success.status, 0, success.stderr);
  assert.equal(JSON.parse(success.stdout).changes[0].after, null);
  assert.equal(run(before).status, 1);
  writeFileSync(after, '{');
  const failure = run(before, after);
  assert.equal(failure.status, 1);
  assert.equal(failure.stdout, '');
});
