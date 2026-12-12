import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

function readNode(node, root) {
  if (!node || typeof node !== 'object' || Array.isArray(node)) {
    throw new Error('Expected a Maven dependency node');
  }

  const { groupId, artifactId, type, version, classifier = '', scope, optional,
    children = [] } = node;
  const segments = [groupId, artifactId, type, version];
  if (!segments.every(value => typeof value === 'string' && /^[^:\s]+$/u.test(value))
    || typeof classifier !== 'string' || (classifier !== '' && !/^[^:\s]+$/u.test(classifier))
    || !(root ? scope === '' : ['compile', 'provided', 'runtime', 'test', 'system', 'import'].includes(scope))
    || !['true', 'false'].includes(optional) || !Array.isArray(children)) {
    throw new Error('Invalid Maven dependency node fields');
  }

  const coordinate = [groupId, artifactId, type, classifier].filter(Boolean).join(':');
  return { coordinate, version, scope, optional: optional === 'true', children };
}

function inventory(tree) {
  const project = readNode(tree, true);
  const entries = new Map();
  const queue = project.children.map(node => ({ node, parents: [] }));
  for (let i = 0; i < queue.length; i += 1) {
    const { node, parents } = queue[i];
    const { coordinate, version, scope, optional, children } = readNode(node, false);
    const entry = entries.get(coordinate) ?? { version, occurrences: new Map() };
    if (entry.version !== version) {
      throw new Error('Expected a resolved dependency tree without omitted nodes');
    }
    const occurrence = { scope, optional, direct: parents.length === 0, parents };
    entry.occurrences.set(JSON.stringify(occurrence), occurrence);
    entries.set(coordinate, entry);
    for (const child of children) {
      queue.push({ node: child, parents: [...parents, coordinate] });
    }
  }
  for (const entry of entries.values()) {
    entry.occurrences = Array.from(entry.occurrences.keys()).sort()
      .map(key => entry.occurrences.get(key));
  }
  return { project: project.coordinate, entries };
}

export function compareTrees(baseline, candidate) {
  const before = inventory(baseline);
  const after = inventory(candidate);
  if (before.project !== after.project) {
    throw new Error('Dependency trees must come from the same Maven module');
  }

  const coordinates = new Set([...before.entries.keys(), ...after.entries.keys()]);
  const changes = [];
  for (const coordinate of [...coordinates].sort()) {
    const previous = before.entries.get(coordinate) ?? null;
    const current = after.entries.get(coordinate) ?? null;
    if (JSON.stringify(previous) !== JSON.stringify(current)) {
      changes.push({ coordinate, before: previous, after: current });
    }
  }
  return { project: before.project, changes };
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  const files = process.argv.slice(2);
  try {
    if (files.length !== 2) {
      throw new Error('Usage: node compare-trees.mjs baseline.json candidate.json');
    }
    const [baseline, candidate] = files.map(file => JSON.parse(readFileSync(file, 'utf8')));
    console.log(JSON.stringify(compareTrees(baseline, candidate), null, 2));
  } catch (error) {
    console.error(error.message);
    process.exitCode = 1;
  }
}
