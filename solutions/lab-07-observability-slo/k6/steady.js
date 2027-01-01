import http from 'k6/http';

// A steady 50 checkouts a second for 2 hours; stop it with: docker compose stop k6
export const options = {
  scenarios: {
    steady: { executor: 'constant-arrival-rate', rate: 50, timeUnit: '1s', duration: '2h',
              preAllocatedVUs: 50, maxVUs: 200 },
  },
};

export default function () {
  http.get(`${__ENV.BASE_URL}/checkout`);
}
