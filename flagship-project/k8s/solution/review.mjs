import { isDeepStrictEqual } from 'node:util';

export async function review(get) {
  const course = '/api/courses/JAVA-CORE';
  const direct = await get('/api/catalog/courses/JAVA-CORE');
  const detail = await get(course);
  if (direct.status !== 200 || detail.status !== 200 || detail.headers.has('X-Catalog-Source')) {
    throw new Error('Expected live catalog and Web responses');
  }
  const body = await direct.json();
  if (body?.code !== 'JAVA-CORE' || !Array.isArray(body.lessons)
      || body.lessons.length !== 3 || !isDeepStrictEqual(body, await detail.json())) {
    throw new Error('Course contract mismatch');
  }

  const session = await get('/api/session');
  if (session.status !== 200 || (await session.json()).enabled !== true) {
    throw new Error('Login is not enabled');
  }
  const progress = await get(course + '/progress');
  await progress.body?.cancel();
  if (progress.status !== 401) throw new Error('Anonymous progress must return 401');

  return { catalog: direct.status, web: detail.status, lessons: body.lessons.length,
    loginEnabled: true, anonymousProgress: progress.status };
}
