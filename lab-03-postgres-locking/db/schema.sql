-- Part A: 1,000,000 orders from 10,000 customers, over one year
CREATE TABLE orders (
    id          bigserial   PRIMARY KEY,
    customer_id bigint      NOT NULL,
    status      text        NOT NULL,
    total_cents bigint      NOT NULL,
    created_at  timestamptz NOT NULL
);

INSERT INTO orders (customer_id, status, total_cents, created_at)
SELECT 1 + (n % 10000),
       (ARRAY['placed', 'paid', 'shipped', 'delivered'])[1 + (n % 4)],
       500 + (n * 37) % 20000,
       timestamptz '2026-01-01' + (n * interval '31 seconds')
FROM generate_series(1, 1000000) AS n;

VACUUM ANALYZE orders;   -- statistics for the planner, and a visibility map for index-only scans

-- Part B: accounts for deposits and transfers
CREATE TABLE accounts (
    id            bigint PRIMARY KEY,
    balance_cents bigint NOT NULL,
    version       bigint NOT NULL DEFAULT 0
);

INSERT INTO accounts (id, balance_cents) VALUES (1, 0), (2, 0);
