# Lab 10.02: Cache-aside with stampede protection

Follow the lesson. Quick reference:

    docker compose up -d --build redis postgres app1 app2           # CACHE_MODE=none
    CACHE_MODE=singleflight docker compose up -d --build app1 app2  # or lock
    docker compose --profile test run --rm test                     # tests
    docker compose --profile load run --rm k6                       # hot key, 1,000 requests a second
    curl -s localhost:8081/stats                                    # database loads in the last run
    docker compose down -v                                          # clean up
