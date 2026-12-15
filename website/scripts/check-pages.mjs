import assert from 'node:assert/strict';
import { access, readFile } from 'node:fs/promises';

const dist = new URL('../.vitepress/dist/', import.meta.url);
const base = (process.env.PAGES_BASE_PATH || '').replace(/\/+$/, '') + '/';
const html = await readFile(new URL('index.html', dist), 'utf8');

// A project page can return 200 even when its assets point at the domain root.
for (const [name, pattern] of [
  ['stylesheet', /<link\b[^>]*href="([^"]*\/assets\/style\.[^"]+\.css)"/],
  ['application', /<script\b[^>]*src="([^"]*\/assets\/app\.[^"]+\.js)"/],
  ['roadmap', /<a\b[^>]*href="([^"]*\/zh-CN\/roadmap\/)"/]
]) {
  const href = html.match(pattern)?.[1];
  assert(href, `Missing ${name} in built homepage`);
  assert(href.startsWith(base), `${name}: expected base ${base}, got ${href}`);
  const path = href.slice(base.length);
  await access(new URL(path.endsWith('/') ? path + 'index.html' : path, dist));
}
console.log(`Verified homepage assets and roadmap under ${base}`);
