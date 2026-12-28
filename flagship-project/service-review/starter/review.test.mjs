import test from 'node:test';
import { withServices } from '../scenario.mjs';
import { reviewSplit } from './review.mjs';

test.skip('catalog outage isolates progress writes and restart preserves the contract', async () => {
  await withServices(reviewSplit);
});
