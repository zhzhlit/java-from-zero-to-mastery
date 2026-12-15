import { once } from 'node:events';
import { createServer } from 'node:http';

export async function listen(t, handle) {
  const server = createServer(handle);
  server.listen(0, '127.0.0.1');
  await once(server, 'listening');
  t.after(() => {
    server.close();
    server.closeAllConnections();
  });
  return server.address().port;
}

export async function backend(t, title) {
  const state = { readiness: 'UP', title };
  const port = await listen(t, async (request, response) => {
    if (request.url === '/actuator/health/readiness') {
      await state.beforeReadiness?.();
      response.writeHead(state.readiness === 'UP' ? 200 : 503);
      response.end(JSON.stringify({ status: state.readiness }));
    } else if (request.url === '/api/courses') {
      await state.beforeCourses?.();
      response.writeHead(200);
      response.end(JSON.stringify([{ id: 1, title: state.title }]));
    } else {
      response.writeHead(404).end();
    }
  });
  return { target: { port, title }, state };
}

export const request = (port, path = '/api/courses', method = 'GET') =>
  fetch(`http://127.0.0.1:${port}${path}`, { method, signal: AbortSignal.timeout(5000) });
