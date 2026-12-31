import test from 'node:test';
import { withServices } from '../scenario.mjs';
import { reviewCatalogValidators, reviewSplit } from './review.mjs';

test('gateway scopes validators and catalog outage does not block progress writes', async () => {
  await withServices(async services => {
    await reviewCatalogValidators(services);
    await reviewSplit(services);
  });
});
