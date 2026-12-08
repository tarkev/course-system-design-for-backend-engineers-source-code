# System Design for Backend Engineers: labs

Starter code for the labs of the Tarkev course *System Design for Backend Engineers*.

Each lab has two branches:

| Lab | Start branch | Solution branch |
| --- | --- | --- |
| 10.01 Token-bucket rate limiter on Redis | `lab-01-start` | `lab-01-solution` |
| 10.02 Cache-aside with stampede protection | `lab-02-start` | `lab-02-solution` |
| 10.03 Postgres plans, lost updates and locking | `lab-03-start` | `lab-03-solution` |
| 10.04 A consistent-hash ring with virtual nodes | `lab-04-start` | `lab-04-solution` |
| 10.05 Transactional outbox and idempotent Kafka consumer | `lab-05-start` | `lab-05-solution` |
| 10.06 A Temporal saga for checkout | `lab-06-start` | `lab-06-solution` |
| 10.07 OpenTelemetry, Prometheus and Grafana | `lab-07-start` | `lab-07-solution` |

Check out a lab's start branch, open its folder, and follow the lesson. Everything runs in Docker
Compose, including the Java 21 build, the tests and the load tests, so you need only Docker with
Compose v2 and about 4 GB of memory for Docker.

Every image is pinned to an exact version. If you change a version, the outputs in the lessons
may differ.
