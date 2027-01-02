import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { parseDocument } from 'yaml';
import { REQUIRED_JOBS } from '../../exercises/ci/gates/solution/require-success.mjs';

export const workflowUrl = new URL('../../.github/workflows/ci.yml', import.meta.url);

export function parseWorkflow(source) {
  const document = parseDocument(source, { version: '1.2', uniqueKeys: true });
  if (document.errors.length) throw new Error(document.errors.map(error => error.message).join('\n'));
  return document.toJS();
}

const needs = job => job.needs === undefined ? [] : Array.isArray(job.needs) ? job.needs : [job.needs];
const hasRun = (job, command) => assert(job.steps.some(step => step.run?.trim() === command), `Missing command: ${command}`);
const hasAction = (job, action) => job.steps.find(step => step.uses === action);

export function loggedCommand(command, file) {
  return `set -o pipefail\n${command} 2>&1 | tee target/ci-evidence/${file}`;
}

const REPORTS = {
  'verify-java': { name: 'java-reports', path: '**/target/surefire-reports/*.txt\n**/target/failsafe-reports/*.txt', condition: '${{ failure() }}' },
  'verify-docs': { name: 'docs-reports', path: 'target/ci-evidence/*.log', condition: '${{ failure() }}' },
  'verify-containers': { name: 'integration-reports', path: '**/target/surefire-reports/*.txt\n**/target/failsafe-reports/*.txt', condition: '${{ failure() }}' },
  verify: { name: 'ci-results', path: 'target/ci-evidence/ci-results.json', condition: '${{ !cancelled() }}' }
};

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
    const report = REPORTS[id];
    const uploadName = report ? `${report.name}-\${{ github.sha }}-\${{ github.run_attempt }}` : null;
    const reportSteps = job.steps.filter(step => step.uses === 'actions/upload-artifact@v4' && step.with?.name === uploadName);
    if (report) {
      assert.equal(reportSteps.length, 1, `${id} must have one scoped evidence upload`);
      const upload = reportSteps[0];
      assert.equal(upload.if, report.condition);
      assert.equal(upload.with.path.trim(), report.path);
      assert.equal(upload.with['retention-days'], 3);
      assert.equal(upload.with['if-no-files-found'], id === 'verify' ? 'error' : 'warn');
      assert.equal(upload.run, undefined);
    }
    for (const step of job.steps) {
      assert(step['continue-on-error'] === undefined || step['continue-on-error'] === false);
      if (!reportSteps.includes(step)) assert.equal(step.if, undefined, `${id} steps must not silently skip validation`);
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
  hasRun(java, 'java exercises/extensions/jar/solution/src/main/java/io/github/javamastery/exercises/jar/ReactorLookup.java --check-pairs . exercises');
  assert.equal(hasAction(java, 'actions/setup-node@v4')?.with['node-version'], '22');
  const review = 'node --test flagship-project/service-review/solution/review.test.mjs';
  hasRun(java, review);
  assert(java.steps.findIndex(step => step.run?.trim() === review)
    > java.steps.findIndex(step => step.run?.trim() === 'mvn -B clean verify'), 'Build service artifacts before review');
  hasRun(docs, 'mkdir -p target/ci-evidence');
  for (const [command, file] of [
    ['npm ci --prefix website', 'install.log'], ['npm run test:ci --prefix website', 'tests.log'],
    ['npm run check:ci --prefix website', 'workflow.log'], ['npm run check:links --prefix website', 'links.log'],
    ['npm run docs:build --prefix website', 'build.log'],
    ['npm ci --prefix flagship-project/course-manager-ui', 'ui-install.log'],
    ['npm test --prefix flagship-project/course-manager-ui', 'ui-tests.log'],
    ['npm run build --prefix flagship-project/course-manager-ui', 'ui-build.log']
  ]) {
    const run = loggedCommand(command, file);
    hasRun(docs, run);
    assert.equal(docs.steps.find(step => step.run?.trim() === run).shell, 'bash');
  }

  assert.deepEqual(needs(containers), ['verify-java']);
  assert.equal(containers.services.redis.image, 'redis:7.4-alpine');
  assert(containers.services.redis.ports.includes('6379:6379'));
  hasRun(containers, 'mvn -B -pl flagship-project/course-manager-web/solution -Dtest=ProgressStatsTest -Dstats.redis.port=6379 test');
  assert.equal(hasAction(containers, 'actions/setup-java@v4')?.with['java-version'], '21');
  for (const command of [
    'mvn -B -pl exercises/middleware/redis/solution,exercises/middleware/messaging/solution,exercises/middleware/review/solution -am verify -Predis-it',
    'mvn -B -pl flagship-project/catalog-service/solution -am clean verify',
    'bash flagship-project/catalog-service/verify-image.sh solution',
    'mvn -B -pl flagship-project/course-manager-web/solution,flagship-project/course-gateway/solution -am clean verify',
    'bash flagship-project/verify-compose.sh',
    'mvn -B -pl exercises/cloud/health/solution -am verify -Pcontainer-it',
    'mvn -B -pl exercises/cloud/postgres/solution -am verify -Pcompose-it',
    'mvn -B -pl exercises/cloud/metrics/solution -am verify -Pprometheus-it'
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

  const catalog = jobs['verify-catalog-delivery'];
  const catalogArtifact = 'catalog-jar-${{ github.sha }}';
  assert.deepEqual(needs(catalog), ['verify-java']);
  const catalogUpload = java.steps.find(step => step.uses === 'actions/upload-artifact@v4'
    && step.with?.name === catalogArtifact);
  assert.equal(catalogUpload?.with.path, 'target/catalog-delivery/');
  assert.equal(catalogUpload.with['if-no-files-found'], 'error');
  assert.equal(catalogUpload.with.overwrite, true);
  const stageCatalog = java.steps.findIndex(step => step.run?.includes('catalog-capstone-solution-*.jar'));
  assert(stageCatalog > java.steps.findIndex(step => step.run === 'mvn -B clean verify'));
  assert(java.steps.indexOf(catalogUpload) > stageCatalog);
  assert.deepEqual(catalog.steps.map(step => step.uses ?? step.run), [
    'actions/setup-java@v4', 'actions/download-artifact@v4', 'bash verify-catalog.sh catalog.jar'
  ]);
  assert.equal(catalog.steps[0].with['java-version'], '21');
  assert.deepEqual(catalog.steps[1].with, { name: catalogArtifact, path: 'catalog' });
  assert.equal(catalog.steps[2]['working-directory'], 'catalog');

  assert.equal(gate.name ?? 'verify', 'verify');
  assert.deepEqual(needs(gate).toSorted(), [...REQUIRED_JOBS].sort());
  assert.equal(gate.if, '${{ always() }}');
  assert(hasAction(gate, 'actions/checkout@v4'));
  assert.equal(hasAction(gate, 'actions/setup-node@v4')?.with['node-version'], '22');
  const check = gate.steps.find(step => step.run === 'node exercises/ci/gates/solution/require-success.mjs');
  assert(check, 'Unified gate must run the tested solution');
  assert.equal(check.env.NEEDS_JSON, '${{ toJSON(needs) }}');
  const evidence = gate.steps.find(step => step.run === 'node exercises/ci/gates/solution/write-evidence.mjs');
  assert(evidence, 'Gate must save bounded evidence before evaluating results');
  assert.equal(evidence.env.NEEDS_JSON, '${{ toJSON(needs) }}');
  const evidenceUpload = gate.steps.find(step => step.with?.name === 'ci-results-${{ github.sha }}-${{ github.run_attempt }}');
  assert(gate.steps.indexOf(evidence) < gate.steps.indexOf(check));
  assert(gate.steps.indexOf(check) < gate.steps.indexOf(evidenceUpload));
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
