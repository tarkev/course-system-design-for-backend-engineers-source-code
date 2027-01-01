package labs.outbox;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** The payment service's effect: charge the order. */
public class PaymentProcessor {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public PaymentProcessor(JdbcTemplate jdbc, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.tx = tx;
    }

    /** Charges every event it is given, including one it has seen before. */
    public void naive(OrderEvent event) {
        charge(event);
    }

    /** Records the event id and the charge in one transaction; a repeat changes nothing. */
    public boolean idempotent(OrderEvent event) {
        return Boolean.TRUE.equals(tx.execute(s -> {
            int fresh = jdbc.update(
                    "INSERT INTO processed_events (event_id) VALUES (?) ON CONFLICT DO NOTHING", event.eventId());
            if (fresh == 0) {
                return false;                      // seen before: skip the effect
            }
            charge(event);
            return true;
        }));
    }

    private void charge(OrderEvent event) {
        jdbc.update("INSERT INTO charges (order_id, amount_cents, event_id) VALUES (?, ?, ?)",
                event.orderId(), event.amountCents(), event.eventId());
    }
}
