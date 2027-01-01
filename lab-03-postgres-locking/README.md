# Lab 10.03: Postgres plans, lost updates and locking

Follow the lesson. Quick reference:

    docker compose up -d --build postgres app                         # DEPOSIT_MODE=naive
    docker compose exec postgres psql -U shop -d shop                 # part A: plans
    DEPOSIT_MODE=for-update docker compose up -d --build app          # or optimistic
    TRANSFER_LOCKING=by-id docker compose up -d --build app           # or as-given
    docker compose --profile test run --rm test                       # tests
    docker compose --profile load run --rm k6                         # 10,000 deposits
    K6_SCRIPT=transfers.js docker compose --profile load run --rm k6  # transfers for 20 s
    docker compose down -v                                            # clean up
