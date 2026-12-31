import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

export const REQUIRED_JOBS = Object.freeze([
  'verify-java', 'verify-docs', 'verify-containers', 'verify-delivery', 'verify-catalog-delivery'
]);

export function requireSuccessfulJobs(needs) {
  if (!needs || typeof needs !== 'object' || Array.isArray(needs)) {
    throw new TypeError('CI needs must be an object');
  }
  const failed = REQUIRED_JOBS.filter(id => !Object.hasOwn(needs, id) || needs[id]?.result !== 'success');
  if (failed.length) throw new Error(`Required CI jobs did not succeed: ${failed.join(', ')}`);
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  try {
    requireSuccessfulJobs(JSON.parse(process.env.NEEDS_JSON ?? 'null'));
    console.log('All required CI jobs succeeded');
  } catch (error) {
    console.error(error instanceof SyntaxError ? 'Invalid NEEDS_JSON' : error.message);
    process.exitCode = 1;
  }
}
