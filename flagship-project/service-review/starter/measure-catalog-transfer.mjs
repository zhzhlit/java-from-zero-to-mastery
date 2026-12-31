import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { withServices } from '../scenario.mjs';

const route = '/api/catalog/courses/JAVA-CORE';

export async function measureCatalogTransfer({ original, sendRaw }, samples = 5) {
  if (!Number.isSafeInteger(samples) || samples < 1 || samples > 100) {
    throw new RangeError('Expected 1 to 100 samples per request mode');
  }
  let unconditionalBytes = 0;
  let revalidatedBytes = 0;
  for (let sample = 0; sample < samples; sample++) {
    const pair = await measurePair(original.body, sendRaw);
    unconditionalBytes += pair.unconditionalBytes;
    revalidatedBytes += pair.revalidatedBytes;
  }
  return { samplesPerMode: samples, unconditionalBytes, revalidatedBytes,
    savedBodyBytes: unconditionalBytes - revalidatedBytes };
}

async function measurePair(expected, sendRaw) {
  throw new Error('Measure matched 200 and 304 responses for the public catalog route');
}

if (process.argv[1] && fileURLToPath(import.meta.url) === resolve(process.argv[1])) {
  console.log(JSON.stringify(await withServices(measureCatalogTransfer), null, 2));
}
