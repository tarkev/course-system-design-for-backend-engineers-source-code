# Lab 10.05: Transactional outbox and idempotent Kafka consumer

Follow the lesson. Quick reference:

    docker compose up -d --build postgres kafka orders payments
    ORDER_MODE=outbox CRASH_RATE=0.05 docker compose up -d --build orders
    PAYMENT_MODE=idempotent docker compose up -d --build payments
    docker compose --profile load run --rm k6                              # 1,000 orders
    docker compose exec postgres psql -U shop -d shop -f /sql/check.sql    # counts
    docker compose exec postgres psql -U shop -d shop -f /sql/reset.sql    # empty the tables
    docker compose kill payments                                           # SIGKILL mid-batch
    docker compose --profile test run --rm test
    docker compose down -v
