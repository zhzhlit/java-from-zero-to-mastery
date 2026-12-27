import assert from 'node:assert/strict';
import test from 'node:test';
import { citationLink } from '../src/citation.ts';

test('citations point to the numbered source line in the public guide', () => {
  const path = 'docs/zh-CN/guide/01-getting-started/06-arrays.md';
  assert.equal(citationLink({ path, line: 43 }),
    'https://github.com/zhzhlit/java-from-zero-to-mastery/blob/main/' + path + '#L43');
  for (const line of [0, -1, 1.5, '43']) assert.equal(citationLink({ path, line }), undefined);
  for (const other of ['https://example.com', path + '?q=x', path.replace('06-arrays', '../06-arrays')]) {
    assert.equal(citationLink({ path: other, line: 43 }), undefined);
  }
});
