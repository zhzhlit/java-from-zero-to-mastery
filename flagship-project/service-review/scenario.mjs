import { execFile, spawn } from 'node:child_process';
import { readdir } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { createInterface } from 'node:readline';
import { promisify } from 'node:util';

const root = new URL('../', import.meta.url);
const execute = promisify(execFile);
const javaEnv = () => ({ PATH: process.env.PATH, JAVA_HOME: process.env.JAVA_HOME, LANG: process.env.LANG });

async function jar(module) {
  const target = new URL(`${module}/solution/target/`, root);
  const files = (await readdir(target)).filter(name => name.endsWith('-exec.jar'));
  if (files.length !== 1) throw new Error(`Run a clean Maven build for ${module}`);
  return fileURLToPath(new URL(files[0], target));
}

async function launch(args, pattern, cleanup) {
  const child = spawn('java', args, {
    stdio: ['ignore', 'pipe', 'inherit'],
    env: javaEnv()
  });
  const lines = createInterface({ input: child.stdout });
  const closed = new Promise(resolve => child.once('close', resolve));
  let stopped = false;
  async function stop() {
    if (stopped) return;
    stopped = true;
    if (child.pid && child.exitCode === null && !child.signalCode) {
      child.kill();
      const force = setTimeout(() => child.kill('SIGKILL'), 5000);
      try {
        await closed;
      } finally {
        clearTimeout(force);
      }
    }
  }
  cleanup.push(stop);
  const port = await new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error('Service startup timed out')), 45000);
    child.once('error', error => { clearTimeout(timer); reject(error); });
    child.once('close', code => {
      clearTimeout(timer);
      reject(new Error(`Service exited before listening: ${code}`));
    });
    lines.on('line', line => {
      const match = line.match(pattern);
      if (match) {
        clearTimeout(timer);
        resolve(Number(match[1]));
      } else if (/ERROR|Exception:/.test(line)) {
        console.error(line);
      }
    });
  });
  return { port, stop };
}

export async function withServices(review) {
  const cleanup = [];
  const webJar = await jar('course-manager-web');
  const catalogJar = await jar('catalog-service');
  const gateway = fileURLToPath(new URL('course-gateway/solution/target/classes', root));
  const spring = (file, port, ...args) => launch([
    '-jar', file, '--spring.config.location=classpath:/application.properties',
    '--spring.output.ansi.enabled=never', `--server.port=${port}`, ...args
  ], /Tomcat started on port (\d+)/, cleanup);
  const web = port => spring(webJar, 0, '--spring.datasource.url=jdbc:h2:mem:review',
    `--course.catalog.port=${port}`, '--course.catalog.fallback=false');
  try {
    const baseline = await web(0);
    const original = await request(baseline.port, '/api/courses/JAVA-CORE');
    await baseline.stop();

    let catalog = await spring(catalogJar, 0);
    const catalogPort = catalog.port;
    const app = await web(catalogPort);
    const entry = await launch([
      '-Dgateway.port=0', `-Dweb.port=${app.port}`, `-Dcatalog.port=${catalogPort}`,
      '-cp', gateway, 'io.github.javamastery.flagship.gateway.CourseGateway'
    ], /Course gateway: http:\/\/127\.0\.0\.1:(\d+)/, cleanup);
    return await review({
      original,
      send: (path, options) => request(entry.port, path, options),
      sendRaw: (path, options) => rawRequest(entry.port, path, options),
      checkCatalogUpgrade: (baselineFile, candidateFile) =>
        checkCatalogUpgrade(catalogJar, baselineFile, candidateFile),
      stopCatalog: () => catalog.stop(),
      restartCatalog: async ({ snapshotFile } = {}) => {
        const args = snapshotFile ? [`--course.catalog.snapshot-file=${snapshotFile}`] : [];
        catalog = await spring(catalogJar, catalogPort, ...args);
      }
    });
  } finally {
    for (const stop of cleanup.reverse()) await stop();
  }
}

async function checkCatalogUpgrade(jar, baseline, candidate) {
  try {
    const { stdout, stderr } = await execute('java', ['-jar', jar, '--check-catalog-upgrade', baseline, candidate],
      { env: javaEnv(), timeout: 15000 });
    return { code: 0, stdout, stderr };
  } catch (error) {
    // Unexpected process failures or timeouts stop the attempt before any service change.
    if (![2, 3, 4].includes(error.code)) throw error;
    return { code: error.code, stdout: error.stdout, stderr: error.stderr };
  }
}

async function request(port, path, options) {
  const response = await rawRequest(port, path, options);
  const body = response.status === 200 ? await response.json() : null;
  if (response.status !== 200) await response.body?.cancel();
  return { status: response.status, body };
}

function rawRequest(port, path, options) {
  return fetch(`http://127.0.0.1:${port}${path}`, {
    ...options, redirect: 'error', signal: AbortSignal.timeout(6000)
  });
}
