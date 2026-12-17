import assert from 'node:assert/strict';
import test from 'node:test';
import { validPage } from './page.mjs';

const items = Array.from({ length: 10 }, (_, index) => ({
  code: 'LOAD-' + String(100001 + index).slice(1), title: 'Catalog ' + (index + 1), level: 'BASICS'
}));
const page = { total: 5000, page: 1, size: 10, items };

test.skip('accepts only a complete sorted first page', () => {
  assert.equal(validPage(JSON.stringify(page)), true);
  for (const invalid of [
    { total: 10 }, { page: 2 }, { size: 20 }, { items: null }, { items: items.slice(1) },
    { items: items.toReversed() }, { items: Array(10).fill(items[0]) },
    { items: [null, ...items.slice(1)] }, { items: [{ ...items[0], title: 'wrong' }, ...items.slice(1)] }
  ]) {
    assert.equal(validPage(JSON.stringify({ ...page, ...invalid })), false);
  }
});

test.skip('rejects non-page responses without interrupting the run', () => {
  for (const body of ['<html>', '', 'null', '{}', '[]']) assert.equal(validPage(body), false);
});
