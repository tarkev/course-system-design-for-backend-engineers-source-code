import http from 'k6/http';

export const options = {
  scenarios: {
    deposits: { executor: 'shared-iterations', vus: 100, iterations: 10000, maxDuration: '5m' },
  },
  summaryTrendStats: ['p(50)', 'p(99)', 'max'],
};

export function setup() {
  http.post(`${__ENV.BASE_URL}/reset`);    // account 1 back to 100,000 cents
}

export default function () {
  http.post(`${__ENV.BASE_URL}/accounts/1/deposit?cents=1`);
}

export function handleSummary(data) {
  const d = data.metrics.http_req_duration.values;
  const failed = data.metrics.http_req_failed.values.passes;
  return {
    stdout: `deposits=${data.metrics.http_reqs.values.count - 1} failed=${failed} ` +
      `p50=${d['p(50)'].toFixed(1)}ms p99=${d['p(99)'].toFixed(1)}ms max=${d.max.toFixed(0)}ms\n`,
  };
}
