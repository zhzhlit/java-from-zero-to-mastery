import { execFileSync } from 'node:child_process';
import { mkdir, writeFile } from 'node:fs/promises';
import { review } from './solution/review.mjs';

const port = Number(process.argv[2]);
if (!Number.isInteger(port) || port < 1 || port > 65535) throw new Error('Invalid gateway port');
const evidence = await review(path => fetch(`http://127.0.0.1:${port}${path}`, {
  redirect: 'error', signal: AbortSignal.timeout(6000)
}));
const revision = execFileSync('git', ['rev-parse', 'HEAD'], { encoding: 'utf8' }).trim();
const output = JSON.stringify({ revision, checkedAt: new Date().toISOString(), ...evidence }, null, 2);
await mkdir(new URL('./target/', import.meta.url), { recursive: true });
await writeFile(new URL('./target/review.json', import.meta.url), output + '\n');
console.log(output);
