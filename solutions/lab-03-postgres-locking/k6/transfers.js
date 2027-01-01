import http from 'k6/http';
import exec from 'k6/execution';

export const options = {
  scenarios: {
    transfers: { executor: 'constant-vus', vus: 20, duration: '20s', gracefulStop: '5s' },
  },
  summaryTrendStats: ['p(50)', 'p(99)', 'max'],
};

export function setup() {
  http.post(`${__ENV.BASE_URL}/reset`);
}

export default function () {
  // half the transfers go 1 -> 2, half 2 -> 1
  const [from, to] = exec.scenario.iterationInTest % 2 === 0 ? [1, 2] : [2, 1];
  http.post(`${__ENV.BASE_URL}/transfers?from=${from}&to=${to}&cents=1`);
}

export function handleSummary(data) {
  const d = data.metrics.http_req_duration.values;
  const failed = data.metrics.http_req_failed.values.passes;
  return {
    stdout: `transfers=${data.metrics.http_reqs.values.count - 1} failed=${failed} ` +
      `per_second=${((data.metrics.http_reqs.values.count - 1) / 20).toFixed(1)} ` +
      `p50=${d['p(50)'].toFixed(1)}ms p99=${d['p(99)'].toFixed(1)}ms max=${d.max.toFixed(0)}ms\n`,
  };
}
