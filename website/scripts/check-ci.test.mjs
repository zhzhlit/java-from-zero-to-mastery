import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { parseWorkflow, validateWorkflow, workflowUrl } from './check-ci.mjs';

const original = () => parseWorkflow(readFileSync(workflowUrl, 'utf8'));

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
  'validation failure is ignored': workflow => { workflow.jobs['verify-java'].steps.at(-1)['continue-on-error'] = true; },
  'container job is allowed to fail': workflow => { workflow.jobs['verify-containers']['continue-on-error'] = true; },
  'Redis integration profile disappears': workflow => { workflow.jobs['verify-containers'].steps.find(step => step.run?.endsWith('-Predis-it')).run = 'mvn -B verify'; },
  'delivery dependency bypasses container checks': workflow => { workflow.jobs['verify-delivery'].needs = 'verify-java'; },
  'image artifact revision does not match': workflow => { workflow.jobs['verify-delivery'].steps[0].with.name = 'latest'; },
  'delivery rebuilds instead of verifies': workflow => { workflow.jobs['verify-delivery'].steps.at(-1).run += '\ndocker build .\n'; },
  'gate is replaced with unconditional success': workflow => { workflow.jobs.verify.steps.at(-1).run = 'exit 0'; },
  'gate input is not the real needs results': workflow => { workflow.jobs.verify.steps.at(-1).env.NEEDS_JSON = '{}'; },
  'Java runtime version drifts': workflow => { workflow.jobs['verify-java'].steps[1].with['java-version'] = '17'; },
  'CI gains write permissions': workflow => { workflow.permissions.contents = 'write'; },
  'untrusted trigger changes': workflow => { delete workflow.on.pull_request; workflow.on.pull_request_target = null; }
};

for (const [name, mutate] of Object.entries(regressions)) {
  test(`rejects regression: ${name}`, () => {
    const workflow = original();
    mutate(workflow);
    assert.throws(() => validateWorkflow(workflow));
  });
}
