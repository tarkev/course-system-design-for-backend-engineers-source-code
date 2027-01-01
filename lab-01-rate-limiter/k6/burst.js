import http from 'k6/http';
import { Counter } from 'k6/metrics';

const allowed = new Counter('allowed');
const rejected = new Counter('rejected');
const RATE = 5;
const BURST = 10;

export const options = {
  vus: Number(__ENV.VUS || 50),
  duration: __ENV.DURATION || '20s',
  summaryTrendStats: ['avg', 'p(99)'],
};

export function setup() {
  return { key: `load-${Date.now()}` };  // a fresh, full bucket for every run
}

export default function (data) {
  const res = http.get(`${__ENV.BASE_URL}/quote`, { headers: { 'X-Api-Key': data.key } });
  if (res.status === 200) allowed.add(1);
  else if (res.status === 429) rejected.add(1);
}

export function handleSummary(data) {
  const seconds = data.state.testRunDurationMs / 1000;
  const ok = data.metrics.allowed ? data.metrics.allowed.values.count : 0;
  const no = data.metrics.rejected ? data.metrics.rejected.values.count : 0;
  const limit = Math.floor(BURST + RATE * seconds);
  const p99 = data.metrics.http_req_duration.values['p(99)'];
  return {
    stdout: `requests=${ok + no} allowed=${ok} rejected=${no} ` +
      `limit=${limit} over=${Math.max(0, ok - limit)} p99=${p99.toFixed(1)}ms\n`,
  };
}
