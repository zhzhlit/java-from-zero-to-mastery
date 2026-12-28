import assert from 'node:assert/strict';

const detail = '/api/courses/JAVA-CORE';
const direct = '/api/catalog/courses/JAVA-CORE';
const progress = detail + '/progress';

export async function reviewSplit({ original, send, stopCatalog, restartCatalog }) {
  throw new Error('Compare contracts, isolate a catalog outage and verify recovery');
}
