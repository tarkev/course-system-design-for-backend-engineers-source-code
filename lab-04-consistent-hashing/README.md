# Lab 10.04: A consistent-hash ring with virtual nodes

Follow the lesson. Quick reference:

    docker compose run --rm lab              # build and run the experiment (MD5)
    HASH=java docker compose run --rm lab    # the same with String.hashCode
    docker compose run --rm test             # tests
    docker compose down -v                   # clean up
