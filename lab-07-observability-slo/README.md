# Lab 10.07: OpenTelemetry, Prometheus and Grafana

Follow the lesson. Quick reference:

    docker compose up -d --build                                    # app, collector, Prometheus, Grafana, Jaeger
    docker compose --profile load up -d k6                          # 50 checkouts a second
    docker compose --profile watch run --rm watch                   # SLI and alerts every 5 s (Ctrl-C to stop)
    docker compose --profile test run --rm test                     # promtool unit tests for the rules
    curl -X POST localhost:9090/-/reload                            # reload rules.yml
    curl -X POST "localhost:8080/admin/latency?ms=600&percent=50"   # inject latency
    curl -X POST "localhost:8080/admin/latency?ms=0"                # remove it
    docker compose --profile load down -v

Grafana: http://localhost:3000 (dashboard "Checkout SLO"). Prometheus: http://localhost:9090. Jaeger: http://localhost:16686.
