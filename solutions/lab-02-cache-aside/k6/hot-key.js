import http from 'k6/http';
import exec from 'k6/execution';

const targets = __ENV.TARGETS.split(',');

export const options = {
  scenarios: {
    hot: {
      executor: 'constant-arrival-rate',   // an open model: arrivals don't wait for responses
      rate: Number(__ENV.RATE || 1000),
      timeUnit: '1s',
      duration: __ENV.DURATION || '30s',
      preAllocatedVUs: 200,
      maxVUs: 3000,
    },
  },
  summaryTrendStats: ['p(50)', 'p(99)', 'max'],
};

export function setup() {
  http.post(`${targets[0]}/stats/reset`);  // cold cache and zero loads for every run
}

export default function () {
  const target = targets[exec.scenario.iterationInTest % targets.length];
  http.get(`${target}/products/1`);
}

export function handleSummary(data) {
  const d = data.metrics.http_req_duration.values;
  const dropped = data.metrics.dropped_iterations ? data.metrics.dropped_iterations.values.count : 0;
  return {
    stdout: `requests=${data.metrics.http_reqs.values.count} dropped=${dropped} ` +
      `p50=${d['p(50)'].toFixed(1)}ms p99=${d['p(99)'].toFixed(1)}ms max=${d.max.toFixed(0)}ms\n`,
  };
}
