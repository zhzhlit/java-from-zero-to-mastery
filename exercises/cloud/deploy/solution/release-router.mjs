const coursesPath = '/api/courses';
const readinessPath = '/actuator/health/readiness';

function release(port, title) {
  if (!Number.isInteger(port) || port < 1 || port > 65535 || typeof title !== 'string'
    || title.trim() === '') {
    throw new Error('A release requires a loopback port and expected course title');
  }
  return Object.freeze({ port, title });
}

async function getJson(target, path, signal) {
  const response = await fetch(`http://127.0.0.1:${target.port}${path}`, {
    redirect: 'error', signal
  });
  if (response.status !== 200) {
    await response.body?.cancel();
    throw new Error(`${path} returned HTTP ${response.status}`);
  }
  return response.json();
}

async function verify(target, timeoutMs) {
  const signal = AbortSignal.timeout(timeoutMs);
  if ((await getJson(target, readinessPath, signal))?.status !== 'UP') {
    throw new Error('Readiness must report UP');
  }
  const courses = await getJson(target, coursesPath, signal);
  if (!Array.isArray(courses) || !courses.some(course => course?.id === 1 && course.title === target.title)) {
    throw new Error('Course smoke check did not return the expected release title');
  }
}

function send(response, status, body) {
  response.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' });
  response.end(JSON.stringify(body));
}

export function createReleaseRouter({ timeoutMs = 2000 } = {}) {
  let active = null;
  let previous = null;
  let switching = false;

  const status = () => ({ active, previous });

  async function switchTo(target) {
    if (switching) throw new Error('A release check is already in progress');
    if (!target) throw new Error('No previous release is available');
    if (active?.port === target.port) throw new Error('The active port cannot be switched in place');
    switching = true;
    try {
      await verify(target, timeoutMs);
      previous = active;
      active = target;
      return status();
    } finally {
      switching = false;
    }
  }

  async function handle(request, response) {
    if (request.method !== 'GET' || request.url !== coursesPath) {
      send(response, 404, { error: 'Unknown route' });
      return;
    }
    // Capture the target once so an in-flight request stays with its original release.
    const target = active;
    if (!target) {
      send(response, 503, { error: 'No active release' });
      return;
    }
    try {
      const courses = await getJson(target, coursesPath, AbortSignal.timeout(timeoutMs));
      send(response, 200, courses);
    } catch {
      send(response, 502, { error: 'Active release did not return a valid response' });
    }
  }

  return {
    promote: async ({ port, title }) => switchTo(release(port, title)),
    rollback: async () => switchTo(previous),
    status,
    handle
  };
}
