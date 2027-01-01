# System Design for Backend Engineers: labs

Starter code and solutions for the labs of the Tarkev course
[*System Design for Backend Engineers*](https://tarkev.com/o/tarkev/courses/system-design-for-backend-engineers?lang=en).

Everything is on the `main` branch. Each lab has a starter folder and a solution folder:

| Lab | Starter code | Solution |
| --- | --- | --- |
| 10.01 Token-bucket rate limiter on Redis | [`lab-01-rate-limiter`](lab-01-rate-limiter) | [`solutions/lab-01-rate-limiter`](solutions/lab-01-rate-limiter) |
| 10.02 Cache-aside with stampede protection | [`lab-02-cache-aside`](lab-02-cache-aside) | [`solutions/lab-02-cache-aside`](solutions/lab-02-cache-aside) |
| 10.03 Postgres plans, lost updates and locking | [`lab-03-postgres-locking`](lab-03-postgres-locking) | [`solutions/lab-03-postgres-locking`](solutions/lab-03-postgres-locking) |
| 10.04 A consistent-hash ring with virtual nodes | [`lab-04-consistent-hashing`](lab-04-consistent-hashing) | [`solutions/lab-04-consistent-hashing`](solutions/lab-04-consistent-hashing) |
| 10.05 Transactional outbox and idempotent Kafka consumer | [`lab-05-outbox-and-idempotent-consumer`](lab-05-outbox-and-idempotent-consumer) | [`solutions/lab-05-outbox-and-idempotent-consumer`](solutions/lab-05-outbox-and-idempotent-consumer) |
| 10.06 A Temporal saga for checkout | [`lab-06-temporal-saga`](lab-06-temporal-saga) | [`solutions/lab-06-temporal-saga`](solutions/lab-06-temporal-saga) |
| 10.07 OpenTelemetry, Prometheus and Grafana | [`lab-07-observability-slo`](lab-07-observability-slo) | [`solutions/lab-07-observability-slo`](solutions/lab-07-observability-slo) |

Open a lab's starter folder and follow the lesson. Everything runs in Docker Compose, including the
Java 21 build, the tests and the load tests, so you need only Docker with Compose v2 and about 4 GB
of memory for Docker.

To see what a solution changes, compare the two folders, for example:

    git diff --no-index lab-01-rate-limiter solutions/lab-01-rate-limiter

A lab and its solution use the same ports and container names, so run `docker compose down` in one
folder before you start the other.

Every image is pinned to an exact version. If you change a version, the outputs in the lessons
may differ.
