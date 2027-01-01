CREATE TABLE inventory (
    sku       text PRIMARY KEY,
    available int  NOT NULL CHECK (available >= 0)
);

CREATE TABLE reservations (
    order_id text    PRIMARY KEY,
    sku      text    NOT NULL,
    quantity int     NOT NULL,
    released boolean NOT NULL DEFAULT false
);

CREATE TABLE payments (
    order_id     text    PRIMARY KEY,
    amount_cents bigint  NOT NULL,
    refunded     boolean NOT NULL DEFAULT false
);

CREATE TABLE shipments (
    order_id text PRIMARY KEY,
    address  text NOT NULL
);

INSERT INTO inventory VALUES ('TICKET-1', 1000);
