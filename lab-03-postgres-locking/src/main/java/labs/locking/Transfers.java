package labs.locking;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Moves money between two accounts, locking both rows first. */
@Component
public class Transfers {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public Transfers(JdbcTemplate jdbc, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.tx = tx;
    }

    /** Locks the source, then the destination: the order the caller gave. */
    public void asGiven(long from, long to, long cents) {
        tx.executeWithoutResult(s -> {
            lock(from);
            lock(to);
            move(from, to, cents);
        });
    }

    /** Locks the lower id first, whatever the direction. */
    public void byId(long from, long to, long cents) {
        tx.executeWithoutResult(s -> {
            lock(Math.min(from, to));
            lock(Math.max(from, to));
            move(from, to, cents);
        });
    }

    private void lock(long id) {
        jdbc.queryForObject("SELECT id FROM accounts WHERE id = ? FOR UPDATE", Long.class, id);
    }

    private void move(long from, long to, long cents) {
        jdbc.update("UPDATE accounts SET balance_cents = balance_cents - ? WHERE id = ?", cents, from);
        jdbc.update("UPDATE accounts SET balance_cents = balance_cents + ? WHERE id = ?", cents, to);
    }
}
