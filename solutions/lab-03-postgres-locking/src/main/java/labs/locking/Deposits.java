package labs.locking;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Three ways to add money to an account. Each runs at PostgreSQL's default, Read Committed. */
@Component
public class Deposits {
    private static final int MAX_ATTEMPTS = 100;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final Stats stats;

    public Deposits(JdbcTemplate jdbc, TransactionTemplate tx, Stats stats) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.stats = stats;
    }

    /** Read, add in Java, write back. */
    public void naive(long id, long cents) {
        tx.executeWithoutResult(s -> {
            long balance = jdbc.queryForObject(
                    "SELECT balance_cents FROM accounts WHERE id = ?", Long.class, id);
            jdbc.update("UPDATE accounts SET balance_cents = ? WHERE id = ?", balance + cents, id);
        });
    }

    /** Pessimistic: lock the row while reading it, so the next depositor waits. */
    public void forUpdate(long id, long cents) {
        tx.executeWithoutResult(s -> {
            long balance = jdbc.queryForObject(
                    "SELECT balance_cents FROM accounts WHERE id = ? FOR UPDATE", Long.class, id);
            jdbc.update("UPDATE accounts SET balance_cents = ? WHERE id = ?", balance + cents, id);
        });
    }

    /** Optimistic: no lock; write only if the version is unchanged, otherwise read again. */
    public void optimistic(long id, long cents) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            var row = jdbc.queryForMap("SELECT balance_cents, version FROM accounts WHERE id = ?", id);
            long balance = (Long) row.get("balance_cents");
            long version = (Long) row.get("version");
            int updated = jdbc.update(
                    "UPDATE accounts SET balance_cents = ?, version = version + 1 WHERE id = ? AND version = ?",
                    balance + cents, id, version);
            if (updated == 1) {
                return;
            }
            stats.retries.incrementAndGet();       // someone wrote first: retry with fresh values
        }
        throw new ConflictException("gave up after " + MAX_ATTEMPTS + " attempts");
    }
}
