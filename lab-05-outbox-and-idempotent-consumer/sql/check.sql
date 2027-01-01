SELECT (SELECT count(*) FROM orders)                  AS orders,
       (SELECT count(*) FROM outbox WHERE sent_at IS NULL) AS unsent,
       (SELECT count(*) FROM charges)                 AS charges,
       (SELECT count(DISTINCT order_id) FROM charges) AS charged_orders,
       (SELECT count(*) FROM charges) - (SELECT count(DISTINCT order_id) FROM charges) AS duplicates;
