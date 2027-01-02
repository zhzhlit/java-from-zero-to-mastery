import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { loggedCommand, parseWorkflow, validateWorkflow, workflowUrl } from './check-ci.mjs';

const original = () => parseWorkflow(readFileSync(workflowUrl, 'utf8'));
const gateCheck = workflow => workflow.jobs.verify.steps.find(step => step.run === 'node exercises/ci/gates/solution/require-success.mjs');

test('the actual CI workflow satisfies its contracts', () => {
  assert.doesNotThrow(() => validateWorkflow(original()));
});

test('duplicate YAML keys are rejected', () => {
  assert.throws(() => parseWorkflow('jobs: {}\njobs: {}\n'));
});

const regressions = {
  'missing required gate dependency': workflow => { workflow.jobs.verify.needs.pop(); },
  'gate lacks always condition': workflow => { delete workflow.jobs.verify.if; },
  'renamed required gate': workflow => { workflow.jobs.verify.name = 'all-good'; },
  'docs wait for Docker': workflow => { workflow.jobs['verify-docs'].needs = 'verify-containers'; },
  'Java silently skips': workflow => { workflow.jobs['verify-java'].if = false; },
  'exercise audit no longer covers exercises': workflow => {
    const step = workflow.jobs['verify-java'].steps.find(entry => entry.run?.includes('--check-pairs'));
    step.run = step.run.replace('--check-pairs . exercises', '--check-pairs . examples');
  },
  'service review uses unbuilt artifacts': workflow => {
    const steps = workflow.jobs['verify-java'].steps;
    const index = steps.findIndex(step => step.run?.includes('service-review'));
    steps.unshift(...steps.splice(index, 1));
  },
  'validation failure is ignored': workflow => { workflow.jobs['verify-java'].steps.find(step => step.run === 'mvn -B clean verify')['continue-on-error'] = true; },
  'container job is allowed to fail': workflow => { workflow.jobs['verify-containers']['continue-on-error'] = true; },
  'Redis integration profile disappears': workflow => { workflow.jobs['verify-containers'].steps.find(step => step.run?.endsWith('-Predis-it')).run = 'mvn -B verify'; },
  'delivery dependency bypasses container checks': workflow => { workflow.jobs['verify-delivery'].needs = 'verify-java'; },
  'image artifact revision does not match': workflow => { workflow.jobs['verify-delivery'].steps[0].with.name = 'latest'; },
  'delivery rebuilds instead of verifies': workflow => { workflow.jobs['verify-delivery'].steps.at(-1).run += '\ndocker build .\n'; },
  'catalog delivery waits for Docker': workflow => { workflow.jobs['verify-catalog-delivery'].needs = 'verify-containers'; },
  'catalog delivery downloads a different revision': workflow => { workflow.jobs['verify-catalog-delivery'].steps[1].with.name = 'latest'; },
  'catalog delivery rebuilds instead of running the artifact': workflow => {
    workflow.jobs['verify-catalog-delivery'].steps[2].run = 'mvn package';
  },
  'gate is replaced with unconditional success': workflow => { gateCheck(workflow).run = 'exit 0'; },
  'gate input is not the real needs results': workflow => { gateCheck(workflow).env.NEEDS_JSON = '{}'; },
  'Java runtime version drifts': workflow => { workflow.jobs['verify-java'].steps[1].with['java-version'] = '17'; },
  'CI gains write permissions': workflow => { workflow.permissions.contents = 'write'; },
  'untrusted trigger changes': workflow => { delete workflow.on.pull_request; workflow.on.pull_request_target = null; },
  'Maven reports expand to the full workspace': workflow => { workflow.jobs['verify-java'].steps.at(-1).with.path = '.'; },
  'diagnostic retention grows silently': workflow => { workflow.jobs['verify-docs'].steps.at(-1).with['retention-days'] = 90; },
  'validation log hides failed commands': workflow => { workflow.jobs['verify-docs'].steps.find(step => step.run?.includes('tee target/ci-evidence/tests.log')).run = 'npm run test:ci --prefix website | tee target/ci-evidence/tests.log'; },
  'successful gate can lose its evidence': workflow => { workflow.jobs.verify.steps.at(-1).with['if-no-files-found'] = 'warn'; },
  'evidence name loses its rerun identity': workflow => { workflow.jobs.verify.steps.at(-1).with.name = 'ci-results-${{ github.sha }}'; },
  'evidence is collected after a failed verdict': workflow => {
    const steps = workflow.jobs.verify.steps;
    const index = steps.findIndex(step => step.run?.endsWith('/write-evidence.mjs'));
    const [evidence] = steps.splice(index, 1);
    steps.splice(steps.indexOf(gateCheck(workflow)) + 1, 0, evidence);
  }
};

for (const [name, mutate] of Object.entries(regressions)) {
  test(`rejects regression: ${name}`, () => {
    const workflow = original();
    mutate(workflow);
    assert.throws(() => validateWorkflow(workflow));
  });
}

test('tee preserves a real failing process exit code and keeps its output', () => {
  const cwd = mkdtempSync(join(tmpdir(), 'java-mastery-ci-pipe-'));
  try {
    mkdirSync(join(cwd, 'target/ci-evidence'), { recursive: true });
    const run = spawnSync('bash', ['-c', loggedCommand("bash -c 'echo diagnostic-failure; exit 17'", 'failure.log')], {
      cwd, encoding: 'utf8'
    });
    assert.equal(run.status, 17, run.stderr);
    assert.match(readFileSync(join(cwd, 'target/ci-evidence/failure.log'), 'utf8'), /diagnostic-failure/);
    const success = spawnSync('bash', ['-c', loggedCommand('echo diagnostic-success', 'success.log')], { cwd, encoding: 'utf8' });
    assert.equal(success.status, 0);
    assert.match(readFileSync(join(cwd, 'target/ci-evidence/success.log'), 'utf8'), /diagnostic-success/);
  } finally {
    rmSync(cwd, { recursive: true, force: true });
  }
});
