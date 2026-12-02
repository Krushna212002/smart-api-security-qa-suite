import http from 'k6/http';
import { check, group, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8086';

export const options = {
  stages: [
    { duration: '10s', target: 50 },
    { duration: '15s', target: 50 },
    { duration: '5s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<500'],
    http_req_failed: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
};

const USERS = [
  { email: 'atharva@claimguard.test', password: 'Policy@123', policyId: 'POL-1001' },
  { email: 'snehal@claimguard.test', password: 'Policy@123', policyId: 'POL-1002' },
];

let cachedToken = null;
let cachedUser = null;

function ensureAuthenticated() {
  if (cachedToken && cachedUser) {
    return { token: cachedToken, user: cachedUser };
  }
  const user = USERS[(__VU - 1) % USERS.length];
  const loginRes = http.post(
    `${BASE_URL}/api/v1/auth/login`,
    JSON.stringify({ email: user.email, password: user.password }),
    { headers: { 'Content-Type': 'application/json' }, tags: { endpoint: 'login' } }
  );

  check(loginRes, {
    'login status is 200': (r) => r.status === 200,
    'login returns bearer token': (r) => Boolean(r.json('token')),
  });

  cachedToken = loginRes.json('token');
  cachedUser = user;
  return { token: cachedToken, user: cachedUser };
}

export default function () {
  const { token, user } = ensureAuthenticated();
  const authHeaders = {
    'Content-Type': 'application/json',
    Authorization: `Bearer ${token}`,
  };

  group('Health & Policy Inspection', () => {
    const healthRes = http.get(`${BASE_URL}/api/v1/health`, { tags: { endpoint: 'health' } });
    check(healthRes, {
      'health status is 200': (r) => r.status === 200,
      'health currency is INR': (r) => r.json('currency') === 'INR',
    });

    const policiesRes = http.get(`${BASE_URL}/api/v1/policies`, {
      headers: authHeaders,
      tags: { endpoint: 'policies_list' },
    });
    check(policiesRes, {
      'policies status is 200': (r) => r.status === 200,
      'policies array non-empty': (r) => Array.isArray(r.json()) && r.json().length >= 1,
    });
  });

  group('Claim Creation, Retrieval & Cleanup', () => {
    const payload = JSON.stringify({
      policyId: user.policyId,
      claimType: 'DIAGNOSTICS',
      amountInr: 12500.00,
      hospitalOrVendor: 'Sahyadri Diagnostics Center',
      description: `k6 virtual user ${__VU} iteration ${__ITER} load verification`,
    });

    const createRes = http.post(`${BASE_URL}/api/v1/claims`, payload, {
      headers: authHeaders,
      tags: { endpoint: 'claims_create' },
    });

    const createdOk = check(createRes, {
      'create claim status is 201': (r) => r.status === 201,
      'create claim returns claimId': (r) => Boolean(r.json('claimId')),
    });

    if (createdOk) {
      const claimId = createRes.json('claimId');

      const getRes = http.get(`${BASE_URL}/api/v1/claims/${claimId}`, {
        headers: authHeaders,
        tags: { endpoint: 'claims_get' },
      });
      check(getRes, {
        'get claim status is 200': (r) => r.status === 200,
        'get claim matches created id': (r) => r.json('claimId') === claimId,
      });

      const delRes = http.del(`${BASE_URL}/api/v1/claims/${claimId}`, null, {
        headers: authHeaders,
        tags: { endpoint: 'claims_delete' },
      });
      check(delRes, {
        'delete claim status is 200': (r) => r.status === 200,
      });
    }
  });

  sleep(0.2);
}

export function handleSummary(data) {
  const duration = data.metrics.http_req_duration ? data.metrics.http_req_duration.values : {};
  const reqs = data.metrics.http_reqs ? data.metrics.http_reqs.values : {};
  const failed = data.metrics.http_req_failed ? data.metrics.http_req_failed.values : {};
  const checks = data.metrics.checks ? data.metrics.checks.values : {};
  const vusMax = data.metrics.vus_max ? data.metrics.vus_max.values.max : 50;

  const p95 = (duration['p(95)'] || 0).toFixed(2);
  const avg = (duration.avg || 0).toFixed(2);
  const max = (duration.max || 0).toFixed(2);
  const totalReqs = reqs.count || 0;
  const rps = (reqs.rate || 0).toFixed(2);
  const failRatePct = ((failed.rate || 0) * 100).toFixed(3);
  const checkRatePct = ((checks.rate || 0) * 100).toFixed(2);

  const md = [
    '## k6 50-VU Load & Performance Test Summary',
    '',
    `| Metric | Value | SLA Threshold |`,
    `| --- | --- | --- |`,
    `| Peak Virtual Users (VUs) | ${vusMax} | 50 VUs |`,
    `| Total HTTP Requests | ${totalReqs} (${rps} req/s) | - |`,
    `| Avg Response Latency | ${avg} ms | - |`,
    `| p95 Response Latency | ${p95} ms | < 500 ms |`,
    `| Max Response Latency | ${max} ms | - |`,
    `| HTTP Request Failure Rate | ${failRatePct}% | < 1.00% |`,
    `| Functional Check Pass Rate | ${checkRatePct}% | > 99.00% |`,
    '',
  ].join('\n');

  return {
    'target/k6-summary.json': JSON.stringify(data, null, 2),
    'target/k6-summary.md': md,
    stdout: `\n${md}\n`,
  };
}
