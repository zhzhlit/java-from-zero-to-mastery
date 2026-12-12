import assert from 'node:assert/strict';
import test from 'node:test';
import { compareTrees } from './compare-trees.mjs';

const dep = (artifactId, fields = {}) => ({
  groupId: 'example', artifactId, type: 'jar', version: '1.0',
  scope: 'compile', classifier: '', optional: 'false', ...fields
});
const project = (...children) => dep('app', { scope: '', children });

test.skip('reports the selected version and path of a changed transitive dependency', () => {
  const before = project(dep('adapter', { children: [dep('driver')] }));
  const after = project(dep('adapter', { children: [dep('driver', { version: '2.0' })] }));
  assert.deepEqual(compareTrees(before, after), {
    project: 'example:app:jar',
    changes: [{
      coordinate: 'example:driver:jar',
      before: { version: '1.0', occurrences: [{
        scope: 'compile', optional: false, direct: false, parents: ['example:adapter:jar']
      }] },
      after: { version: '2.0', occurrences: [{
        scope: 'compile', optional: false, direct: false, parents: ['example:adapter:jar']
      }] }
    }]
  });
});

test.skip('rejects missing artifact coordinates', () => {
  assert.throws(() => compareTrees(project(), project({})), /Maven dependency node/);
});
