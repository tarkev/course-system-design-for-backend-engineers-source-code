CREATE TABLE orders (
    id           bigserial   PRIMARY KEY,
    amount_cents bigint      NOT NULL,
    created_at   timestamptz NOT NULL DEFAULT now()
);

-- Events waiting to be published, written in the same transaction as the order
CREATE TABLE outbox (
    id         bigserial   PRIMARY KEY,
    event_id   uuid        NOT NULL UNIQUE,
    payload    text        NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    sent_at    timestamptz
);
CREATE INDEX outbox_unsent ON outbox (id) WHERE sent_at IS NULL;

-- The payment service's effect: one charge per order, or so we hope
CREATE TABLE charges (
    id           bigserial   PRIMARY KEY,
    order_id     bigint      NOT NULL,
    amount_cents bigint      NOT NULL,
    event_id     uuid        NOT NULL,
    charged_at   timestamptz NOT NULL DEFAULT now()
);

-- Events the payment service has already applied
CREATE TABLE processed_events (
    event_id     uuid        PRIMARY KEY,
    processed_at timestamptz NOT NULL DEFAULT now()
);
