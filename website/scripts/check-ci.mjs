import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { parseDocument } from 'yaml';
import { REQUIRED_JOBS } from '../../exercises/ci-quality-gates/solution/require-success.mjs';

export const workflowUrl = new URL('../../.github/workflows/ci.yml', import.meta.url);

export function parseWorkflow(source) {
  const document = parseDocument(source, { version: '1.2', uniqueKeys: true });
  if (document.errors.length) throw new Error(document.errors.map(error => error.message).join('\n'));
  return document.toJS();
}

const needs = job => job.needs === undefined ? [] : Array.isArray(job.needs) ? job.needs : [job.needs];
const hasRun = (job, command) => assert(job.steps.some(step => step.run?.trim() === command), `Missing command: ${command}`);
const hasAction = (job, action) => job.steps.find(step => step.uses === action);

export function validateWorkflow(workflow) {
  assert.equal(workflow?.name, 'CI');
  assert.deepEqual(Object.keys(workflow.on).sort(), ['pull_request', 'push']);
  assert.deepEqual(workflow.on.push.branches, ['main']);
  assert.deepEqual(workflow.permissions, { contents: 'read' });
  const jobs = workflow.jobs;
  assert.deepEqual(Object.keys(jobs).sort(), [...REQUIRED_JOBS, 'verify'].sort());
  for (const [id, job] of Object.entries(jobs)) {
    assert.equal(job['runs-on'], 'ubuntu-latest');
    assert(Number.isInteger(job['timeout-minutes']) && job['timeout-minutes'] > 0 && job['timeout-minutes'] <= 60);
    assert.equal(job.permissions, undefined, `${id} must inherit read-only permissions`);
    assert(job['continue-on-error'] === undefined || job['continue-on-error'] === false);
    if (id !== 'verify') assert.equal(job.if, undefined, `${id} must not be conditionally skipped`);
    for (const step of job.steps) {
      assert(step['continue-on-error'] === undefined || step['continue-on-error'] === false);
      assert.equal(step.if, undefined, `${id} steps must not silently skip validation`);
    }
  }

  const java = jobs['verify-java'];
  const docs = jobs['verify-docs'];
  const containers = jobs['verify-containers'];
  const delivery = jobs['verify-delivery'];
  const gate = jobs.verify;
  assert.deepEqual(needs(java), []);
  assert.deepEqual(needs(docs), []);
  assert.equal(java.services, undefined);
  assert.equal(docs.services, undefined);
  assert.equal(hasAction(java, 'actions/setup-java@v4')?.with['java-version'], '21');
  assert.equal(hasAction(docs, 'actions/setup-node@v4')?.with['node-version'], '22');
  hasRun(java, 'mvn -B clean verify');
  for (const command of ['npm ci --prefix website', 'npm run test:ci --prefix website',
    'npm run check:ci --prefix website', 'npm run check:links --prefix website', 'npm run docs:build --prefix website']) {
    hasRun(docs, command);
  }

  assert.deepEqual(needs(containers), ['verify-java']);
  assert.equal(containers.services.redis.image, 'redis:7.4-alpine');
  assert.equal(hasAction(containers, 'actions/setup-java@v4')?.with['java-version'], '21');
  for (const command of [
    'mvn -B -pl exercises/redis-cache/solution,exercises/message-queue-basics/solution,exercises/middleware-basics-review/solution -am verify -Predis-it',
    'mvn -B -pl exercises/service-health-basics/solution -am verify -Pcontainer-it',
    'mvn -B -pl exercises/compose-postgres-basics/solution -am verify -Pcompose-it',
    'mvn -B -pl exercises/service-metrics-basics/solution -am verify -Pprometheus-it'
  ]) hasRun(containers, command);
  assert(containers.steps.some(step => step.run?.includes('MiddlewareReviewDemo')));

  assert.deepEqual(needs(delivery), ['verify-containers']);
  const artifact = 'service-image-${{ github.sha }}';
  const upload = hasAction(containers, 'actions/upload-artifact@v4');
  const download = hasAction(delivery, 'actions/download-artifact@v4');
  assert.equal(upload?.with.name, artifact);
  assert.equal(upload.with['if-no-files-found'], 'error');
  assert.equal(download?.with.name, artifact);
  const deliveryRun = delivery.steps.map(step => step.run ?? '').join('\n');
  for (const required of ['sha256sum --check service-image.tar.sha256', 'docker image load --input service-image.tar',
    'org.opencontainers.image.revision', '--read-only', '--cap-drop ALL', '--security-opt no-new-privileges',
    '/actuator/health/readiness', 'Delivered image']) assert(deliveryRun.includes(required), `Missing delivery check: ${required}`);
  assert(!deliveryRun.includes('docker build'), 'Delivery must verify the exported image, not rebuild it');

  assert.equal(gate.name ?? 'verify', 'verify');
  assert.deepEqual(needs(gate).toSorted(), [...REQUIRED_JOBS].sort());
  assert.equal(gate.if, '${{ always() }}');
  assert(hasAction(gate, 'actions/checkout@v4'));
  assert.equal(hasAction(gate, 'actions/setup-node@v4')?.with['node-version'], '22');
  const check = gate.steps.find(step => step.run === 'node exercises/ci-quality-gates/solution/require-success.mjs');
  assert(check, 'Unified gate must run the tested solution');
  assert.equal(check.env.NEEDS_JSON, '${{ toJSON(needs) }}');
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  try {
    validateWorkflow(parseWorkflow(readFileSync(workflowUrl, 'utf8')));
    console.log('CI workflow contracts passed');
  } catch (error) {
    console.error(error.message);
    process.exitCode = 1;
  }
}
