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
        // TODO (step 5): in one transaction, insert the event id into processed_events,
        // ignoring a conflict. Charge only if the insert added a row, and return whether it did.
        naive(event);
        return true;
    }

    private void charge(OrderEvent event) {
        jdbc.update("INSERT INTO charges (order_id, amount_cents, event_id) VALUES (?, ?, ?)",
                event.orderId(), event.amountCents(), event.eventId());
    }
}
