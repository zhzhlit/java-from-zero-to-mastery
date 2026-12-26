import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { parseAllDocuments } from 'yaml';

const root = new URL('../../flagship-project/k8s/', import.meta.url);
const ports = { catalog: 18081, web: 8080, gateway: 18080 };

function load(path) {
  const documents = parseAllDocuments(readFileSync(new URL(path, root), 'utf8'));
  return documents.map(document => {
    assert.deepEqual(document.errors, []);
    return document.toJS();
  });
}

function checkConfig(mode) {
  const configs = load(mode + '/config.yaml');
  assert.equal(configs.length, 3);
  for (const config of configs) assert.equal(config.kind, 'ConfigMap');
  const data = name => configs.find(config => config.metadata.name === name + '-config').data;
  assert.deepEqual(data('catalog'), { SERVER_PORT: String(ports.catalog) });
  assert.deepEqual(data('web'), {
    COURSE_LOGIN_ENABLED: 'true', COURSE_CATALOG_HOST: 'catalog', COURSE_CATALOG_PORT: String(ports.catalog)
  });
  assert.deepEqual(data('gateway'), { JAVA_TOOL_OPTIONS: '-Dweb.host=web -Dcatalog.host=catalog' });
}

test('solution routes to in-cluster services', () => checkConfig('solution'));
test.skip('starter routes to in-cluster services', () => checkConfig('starter'));

for (const [name, port] of Object.entries(ports)) {
  test(name + ' matches its service, config and probes', () => {
    const resources = load('workloads/' + name + '.yaml');
    const find = kind => resources.find(resource => resource.kind === kind);
    const service = find('Service');
    const deployment = find('Deployment');
    const template = deployment.spec.template;
    const pod = template.spec;
    const [container] = pod.containers;
    assert.equal(service.metadata.name, name);
    assert.equal(deployment.metadata.name, name);
    assert.equal(service.spec.type, 'ClusterIP');
    assert.deepEqual(service.spec.selector, { app: name });
    assert.deepEqual(service.spec.selector, template.metadata.labels);
    assert.deepEqual(deployment.spec.selector.matchLabels, template.metadata.labels);
    assert.deepEqual(service.spec.ports, [{ name: 'http', port, targetPort: 'http' }]);
    assert.deepEqual(container.ports, [{ name: 'http', containerPort: port }]);
    assert.deepEqual(container.envFrom, [{ configMapRef: { name: name + '-config' } }]);
    assert.equal(container.imagePullPolicy, 'Never');
    assert.equal(container.image, 'course-' + name + ':v0.12.2');
    assert.equal(pod.automountServiceAccountToken, false);
    assert.equal(pod.securityContext.runAsNonRoot, true);
    assert.equal(container.securityContext.readOnlyRootFilesystem, true);
    assert.deepEqual(container.readinessProbe.httpGet, {
      port: 'http', path: name === 'catalog' ? '/actuator/health/readiness' : '/api/courses'
    });
    if (name === 'catalog') {
      assert.deepEqual(container.livenessProbe.httpGet, { port: 'http', path: '/actuator/health/liveness' });
    }
    if (name !== 'web') {
      assert.equal(container.env, undefined);
      return;
    }

    assert.deepEqual(container.env, ['alice', 'bob'].map(key => ({
      name: 'COURSE_' + key.toUpperCase() + '_PASSWORD',
      valueFrom: { secretKeyRef: { name: 'learners', key } }
    })));
    assert.equal(deployment.spec.replicas, 1);
    assert.equal(deployment.spec.strategy.type, 'Recreate');
    const mount = container.volumeMounts.find(item => item.mountPath === '/data');
    const volume = pod.volumes.find(item => item.name === mount.name);
    const claim = find('PersistentVolumeClaim');
    assert.equal(volume.persistentVolumeClaim.claimName, claim.metadata.name);
    assert.deepEqual(claim.spec.accessModes, ['ReadWriteOnce']);
  });
}
