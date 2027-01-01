import http from 'k6/http';

export const options = {
  scenarios: { orders: { executor: 'shared-iterations', vus: 20, iterations: 1000, maxDuration: '2m' } },
};

export default function () {
  http.post(`${__ENV.BASE_URL}/orders?amountCents=2500`);
}

export function handleSummary(data) {
  const n = data.metrics.http_reqs.values.count;
  const failed = data.metrics.http_req_failed.values.passes;
  return { stdout: `orders sent=${n} succeeded=${n - failed} failed=${failed}\n` };
}
