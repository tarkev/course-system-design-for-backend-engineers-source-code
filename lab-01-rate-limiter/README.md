# Lab 10.01: Token-bucket rate limiter on Redis

Follow the lesson. Quick reference:

    docker compose up -d --build redis app                 # naive limiter
    LIMITER_MODE=lua docker compose up -d --build app      # Lua limiter
    docker compose --profile test run --rm test            # integration tests
    docker compose --profile load run --rm k6              # 50 virtual users for 20 s
    docker compose down -v                                 # clean up
