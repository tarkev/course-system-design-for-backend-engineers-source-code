package labs.saga;

import io.temporal.activity.Activity;
import io.temporal.failure.ApplicationFailure;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.concurrent.ThreadLocalRandom;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Inventory, payments and shipping, all in one database to keep the lab small. In production
 * these are three services; every step is keyed by order id so a retry changes nothing.
 */
public class ShopActivitiesImpl implements ShopActivities {
    private static final Logger log = LoggerFactory.getLogger(ShopActivitiesImpl.class);

    private final DataSource db;
    private final double paymentFailRate;

    public ShopActivitiesImpl(DataSource db, double paymentFailRate) {
        this.db = db;
        this.paymentFailRate = paymentFailRate;
    }

    @Override
    public void reserve(String orderId, String sku, int quantity) {
        inTransaction(c -> {
            if (update(c, "INSERT INTO reservations (order_id, sku, quantity) VALUES (?, ?, ?) ON CONFLICT DO NOTHING",
                    orderId, sku, quantity) == 1) {
                if (update(c, "UPDATE inventory SET available = available - ? WHERE sku = ? AND available >= ?",
                        quantity, sku, quantity) == 0) {
                    // Permanent for this order; the exception rolls the reservation back
                    throw ApplicationFailure.newNonRetryableFailure("sold out: " + sku, "SoldOut");
                }
            }
        });
    }

    @Override
    public void release(String orderId) {
        inTransaction(c -> {
            if (update(c, "UPDATE reservations SET released = true WHERE order_id = ? AND NOT released", orderId) == 1) {
                update(c, """
                        UPDATE inventory i SET available = available + r.quantity
                        FROM reservations r WHERE r.order_id = ? AND i.sku = r.sku""", orderId);
            }
        });
    }

    @Override
    public void charge(String orderId, long amountCents) {
        int attempt = Activity.getExecutionContext().getInfo().getAttempt();
        if (ThreadLocalRandom.current().nextDouble() < paymentFailRate) {
            log.info("charge {} attempt {} failed: payment provider unavailable", orderId, attempt);
            throw new IllegalStateException("payment provider unavailable");
        }
        inTransaction(c -> update(c,
                "INSERT INTO payments (order_id, amount_cents) VALUES (?, ?) ON CONFLICT DO NOTHING", orderId, amountCents));
    }

    @Override
    public void refund(String orderId) {
        inTransaction(c -> update(c, "UPDATE payments SET refunded = true WHERE order_id = ?", orderId));
    }

    @Override
    public void ship(String orderId, String address) {
        if (address.equals("nowhere")) {
            // A permanent failure: retrying will not make the address deliverable
            throw ApplicationFailure.newNonRetryableFailure("address undeliverable: " + address, "Undeliverable");
        }
        inTransaction(c -> update(c,
                "INSERT INTO shipments (order_id, address) VALUES (?, ?) ON CONFLICT DO NOTHING", orderId, address));
    }

    private interface Work {
        void run(Connection c) throws SQLException;
    }

    private void inTransaction(Work work) {
        try (Connection c = db.getConnection()) {
            c.setAutoCommit(false);
            try {
                work.run(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps.executeUpdate();
        }
    }
}
