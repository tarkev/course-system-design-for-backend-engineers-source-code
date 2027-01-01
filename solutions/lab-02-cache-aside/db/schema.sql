CREATE TABLE products (
    id          bigint PRIMARY KEY,
    name        text   NOT NULL,
    price_cents bigint NOT NULL
);

INSERT INTO products (id, name, price_cents)
SELECT n, 'Product ' || n, 1000 + n * 7 FROM generate_series(1, 1000) AS n;
