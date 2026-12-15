import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { REQUIRED_JOBS } from './require-success.mjs';

const STATES = new Set(['success', 'failure', 'cancelled', 'skipped']);

export function createEvidence(needs) {
  if (!needs || typeof needs !== 'object' || Array.isArray(needs)) {
    throw new TypeError('CI needs must be an object');
  }
  const jobs = Object.fromEntries(REQUIRED_JOBS.map(id => {
    const result = !Object.hasOwn(needs, id) ? 'missing'
      : STATES.has(needs[id]?.result) ? needs[id].result : 'invalid';
    return [id, result];
  }));
  return { schemaVersion: 1, jobs };
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  let report;
  try {
    report = createEvidence(JSON.parse(process.env.NEEDS_JSON ?? 'null'));
  } catch {
    report = { schemaVersion: 1, error: 'Invalid CI needs input' };
    process.exitCode = 1;
  }
  try {
    const target = resolve('target/ci-evidence/ci-results.json');
    mkdirSync(dirname(target), { recursive: true });
    writeFileSync(target, `${JSON.stringify(report, null, 2)}\n`, 'utf8');
  } catch {
    console.error('Cannot write CI result evidence');
    process.exitCode = 1;
  }
}
