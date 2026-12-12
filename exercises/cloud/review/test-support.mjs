import { REQUIRED_JOBS } from '../../ci/gates/solution/require-success.mjs';
import { backend, listen } from '../deploy/test-support.mjs';
import { createReleaseRouter } from '../deploy/solution/release-router.mjs';

export async function scenario(t, { promoteBaseline = true } = {}) {
  const blue = await backend(t, 'blue');
  const green = await backend(t, 'green');
  const router = createReleaseRouter();
  const entryPort = await listen(t, router.handle);
  if (promoteBaseline) await router.promote(blue.target);
  const needs = Object.fromEntries(REQUIRED_JOBS.map(job => [job, { result: 'success' }]));
  return { blue, green, options: { needs, router, candidate: green.target, entryPort } };
}

export function failAfterPreflight(candidate) {
  let requests = 0;
  candidate.state.beforeCourses = () => {
    if (++requests > 1) candidate.state.title = 'unexpected-course';
  };
}
