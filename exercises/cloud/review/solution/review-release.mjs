import { requireSuccessfulJobs } from '../../../ci/gates/solution/require-success.mjs';
import { createEvidence } from '../../../ci/gates/solution/write-evidence.mjs';

async function verifyEntry(entryPort, expectedTitle) {
  const response = await fetch(`http://127.0.0.1:${entryPort}/api/courses`, {
    redirect: 'error', signal: AbortSignal.timeout(2000)
  });
  if (response.status !== 200) {
    await response.body?.cancel();
    throw new Error('Entry did not serve the release');
  }
  const courses = await response.json();
  if (!Array.isArray(courses)
    || !courses.some(course => course?.id === 1 && course.title === expectedTitle)) {
    throw new Error('Entry did not serve the expected course');
  }
}

export async function reviewRelease({ needs, router, candidate, entryPort }) {
  if (!Number.isInteger(entryPort) || entryPort < 1 || entryPort > 65535) {
    throw new Error('Entry must be a loopback port');
  }

  const evidence = {
    outcome: 'gate-blocked',
    ci: null,
    preflight: 'not-run',
    smoke: 'not-run',
    rollback: 'not-run',
    rollbackSmoke: 'not-run'
  };
  try {
    evidence.ci = createEvidence(needs);
    requireSuccessfulJobs(needs);
  } catch {
    return evidence;
  }

  const baseline = router.status().active;
  if (!baseline) {
    evidence.outcome = 'no-baseline';
    return evidence;
  }
  if (entryPort === baseline.port || entryPort === candidate?.port || baseline.title === candidate?.title) {
    evidence.outcome = 'invalid-topology';
    return evidence;
  }

  let promoted;
  try {
    promoted = await router.promote(candidate);
    evidence.preflight = 'passed';
  } catch {
    evidence.preflight = 'failed';
    evidence.outcome = 'promotion-rejected';
    return evidence;
  }

  try {
    await verifyEntry(entryPort, promoted.active.title);
    evidence.smoke = 'passed';
    evidence.outcome = 'released';
    return evidence;
  } catch {
    evidence.smoke = 'failed';
  }

  try {
    await router.rollback();
    evidence.rollback = 'passed';
  } catch {
    evidence.rollback = 'failed';
    evidence.outcome = 'rollback-failed';
    return evidence;
  }

  try {
    await verifyEntry(entryPort, baseline.title);
    evidence.rollbackSmoke = 'passed';
    evidence.outcome = 'rolled-back';
  } catch {
    evidence.rollbackSmoke = 'failed';
    evidence.outcome = 'rollback-unverified';
  }
  return evidence;
}
