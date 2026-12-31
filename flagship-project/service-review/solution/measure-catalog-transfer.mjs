import assert from 'node:assert/strict';
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { withServices } from '../scenario.mjs';

const route = '/api/catalog/courses/JAVA-CORE';
const decoder = new TextDecoder('utf-8', { fatal: true });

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
  // Interleave the modes so both see the same service and representation.
  const full = await sendRaw(route);
  assert.equal(full.status, 200);
  const tag = full.headers.get('etag');
  assert.ok(tag, 'baseline response is missing ETag');
  const body = await full.arrayBuffer();
  assert.deepEqual(JSON.parse(decoder.decode(body)), expected);

  const unchanged = await sendRaw(route, { headers: { 'If-None-Match': tag } });
  assert.equal(unchanged.status, 304);
  assert.equal(unchanged.headers.get('etag'), tag);
  const revalidated = await unchanged.arrayBuffer();
  assert.equal(revalidated.byteLength, 0);
  return { unconditionalBytes: body.byteLength, revalidatedBytes: revalidated.byteLength };
}

if (process.argv[1] && fileURLToPath(import.meta.url) === resolve(process.argv[1])) {
  console.log(JSON.stringify(await withServices(measureCatalogTransfer), null, 2));
}
