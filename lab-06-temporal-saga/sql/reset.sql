TRUNCATE reservations, payments, shipments;
UPDATE inventory SET available = 1000 WHERE sku = 'TICKET-1';
