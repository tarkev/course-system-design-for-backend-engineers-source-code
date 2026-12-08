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
        // TODO (step 4): this is still the naive version. Make the read lock the row
        // until the transaction commits.
        naive(id, cents);
    }

    /** Optimistic: no lock; write only if the version is unchanged, otherwise read again. */
    public void optimistic(long id, long cents) {
        // TODO (step 5): read balance_cents and version; update with "AND version = ?" and
        // version = version + 1; if no row was updated, count a retry in stats.retries and try
        // again, up to MAX_ATTEMPTS, then throw ConflictException.
        naive(id, cents);
    }
}
