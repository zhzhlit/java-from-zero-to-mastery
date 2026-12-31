import assert from 'node:assert/strict';
import test from 'node:test';
import { withServices } from '../scenario.mjs';
import { measureCatalogTransfer } from './measure-catalog-transfer.mjs';
import { reviewCatalogRollover } from './review-catalog-rollover.mjs';
import { reviewCatalogValidators, reviewSplit } from './review.mjs';

test.skip('gateway scopes validators and catalog outage does not block progress writes', async () => {
  await withServices(async services => {
    await reviewCatalogValidators(services);
    const report = await measureCatalogTransfer(services, 3);
    assert.equal(report.samplesPerMode, 3);
    assert.ok(report.unconditionalBytes > 0);
    assert.equal(report.revalidatedBytes, 0);
    assert.equal(report.savedBodyBytes, report.unconditionalBytes);
    await reviewSplit(services);
  });
});

test.skip('catalog release gate blocks incompatible changes before restart and preserves rollback', async () => {
  await withServices(reviewCatalogRollover);
});
