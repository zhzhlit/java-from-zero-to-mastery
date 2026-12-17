import http from 'k6/http';
import { check } from 'k6';
import { validPage as solution } from './solution/page.mjs';
import { validPage as starter } from './starter/page.mjs';

if (__ENV.EXERCISE && !['starter', 'solution'].includes(__ENV.EXERCISE)) {
  throw new Error('EXERCISE must be starter or solution');
}
const validPage = __ENV.EXERCISE === 'starter' ? starter : solution;
const url = 'http://127.0.0.1:18090/api/courses/catalog/pages?q=catalog&order=ASC&page=1&size=10';
const iterations = __ENV.WARMUP === '1' ? 250 : 20000;

export const options = {
  scenarios: {
    catalog: { executor: 'per-vu-iterations', vus: 4, iterations, maxDuration: '1m' }
  },
  thresholds: {
    checks: ['rate==1'],
    http_req_failed: ['rate==0'],
    iterations: [`count==${4 * iterations}`]
  },
  summaryTrendStats: ['med', 'p(95)', 'p(99)']
};

export default function () {
  const response = http.get(url, { redirects: 0, timeout: '3s' });
  check(response, {
    'expected sorted catalog page': res => res.status === 200 && validPage(res.body)
  });
}
