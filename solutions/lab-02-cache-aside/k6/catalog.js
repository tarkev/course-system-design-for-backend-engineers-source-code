import http from 'k6/http';
import exec from 'k6/execution';

const targets = __ENV.TARGETS.split(',');

const scenarios = {
  browse: {                                 // 500 requests a second over 1,000 products
    executor: 'constant-arrival-rate',
    rate: 500,
    timeUnit: '1s',
    duration: '40s',
    preAllocatedVUs: 200,
    maxVUs: 3000,
  },
};
if (__ENV.FLUSH !== 'no') {
  scenarios.flush = {                       // one cache flush, 20 seconds in
    executor: 'shared-iterations', exec: 'flush', vus: 1, iterations: 1, startTime: '20s',
  };
}

export const options = { scenarios, summaryTrendStats: ['p(50)', 'p(99)', 'max'] };

export function setup() {
  http.post(`${targets[0]}/stats/reset`);
  http.post(`${targets[0]}/cache/warm`);    // start warm: every product cached
}

export default function () {
  const target = targets[exec.scenario.iterationInTest % targets.length];
  const id = 1 + Math.floor(Math.random() * 1000);
  http.get(`${target}/products/${id}`, { timeout: '60s' });
}

export function flush() {
  http.post(`${targets[0]}/cache/flush`);
}

export function handleSummary(data) {
  const d = data.metrics.http_req_duration.values;
  const dropped = data.metrics.dropped_iterations ? data.metrics.dropped_iterations.values.count : 0;
  return {
    stdout: `requests=${data.metrics.http_reqs.values.count} dropped=${dropped} ` +
      `p50=${d['p(50)'].toFixed(1)}ms p99=${d['p(99)'].toFixed(1)}ms max=${d.max.toFixed(0)}ms\n`,
  };
}
