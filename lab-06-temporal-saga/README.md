# Lab 10.06: A Temporal saga for checkout

Follow the lesson. Quick reference:

    docker compose up -d --build postgres temporal worker
    docker compose --profile run run --rm starter                          # 100 checkouts
    UNDELIVERABLE_EVERY=10 docker compose --profile run run --rm starter   # every 10th fails to ship
    PAYMENT_FAIL_RATE=0.3 docker compose up -d worker                      # transient payment failures
    HOLD_SECONDS=10 docker compose --profile run run --rm starter          # a 10 s durable timer
    WORKFLOW_VERSION=v2 docker compose up -d worker                        # deploy the reordered workflow
    docker compose exec postgres psql -U shop -d shop -f /sql/check.sql
    docker compose exec postgres psql -U shop -d shop -f /sql/reset.sql
    docker compose --profile test run --rm test
    docker compose down -v

The Temporal Web UI is at http://localhost:8233.
