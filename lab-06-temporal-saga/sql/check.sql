SELECT (SELECT count(*) FROM shipments)                       AS shipped,
       (SELECT count(*) FROM reservations WHERE released)     AS released,
       (SELECT count(*) FROM payments WHERE refunded)         AS refunded,
       (SELECT count(*) FROM reservations r WHERE NOT released
          AND NOT EXISTS (SELECT 1 FROM shipments s WHERE s.order_id = r.order_id)) AS stranded_stock,
       (SELECT count(*) FROM payments p WHERE NOT refunded
          AND NOT EXISTS (SELECT 1 FROM shipments s WHERE s.order_id = p.order_id)) AS charged_not_shipped,
       (SELECT available FROM inventory WHERE sku = 'TICKET-1') AS available;
