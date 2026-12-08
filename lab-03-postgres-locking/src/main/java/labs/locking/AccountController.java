package labs.locking;

import java.sql.SQLException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AccountController {
    private final Deposits deposits;
    private final Transfers transfers;
    private final JdbcTemplate jdbc;
    private final Stats stats;
    private final String depositMode;
    private final String transferLocking;

    public AccountController(Deposits deposits, Transfers transfers, JdbcTemplate jdbc, Stats stats,
                             @Value("${deposit.mode}") String depositMode,
                             @Value("${transfer.locking}") String transferLocking) {
        this.deposits = deposits;
        this.transfers = transfers;
        this.jdbc = jdbc;
        this.stats = stats;
        this.depositMode = depositMode;
        this.transferLocking = transferLocking;
    }

    @PostMapping("/accounts/{id}/deposit")
    public void deposit(@PathVariable long id, @RequestParam long cents) {
        switch (depositMode) {
            case "naive" -> deposits.naive(id, cents);
            case "for-update" -> deposits.forUpdate(id, cents);
            case "optimistic" -> deposits.optimistic(id, cents);
            default -> throw new IllegalStateException("deposit.mode must be naive, for-update or optimistic");
        }
    }

    @PostMapping("/transfers")
    public void transfer(@RequestParam long from, @RequestParam long to, @RequestParam long cents) {
        try {
            if (transferLocking.equals("by-id")) {
                transfers.byId(from, to, cents);
            } else {
                transfers.asGiven(from, to, cents);
            }
        } catch (DataAccessException e) {
            if (e.getMostSpecificCause() instanceof SQLException sql && "40P01".equals(sql.getSQLState())) {
                stats.deadlocks.incrementAndGet();   // PostgreSQL chose this transaction as the victim
                throw new ConflictException("deadlock detected");
            }
            throw e;
        }
    }

    @GetMapping("/accounts/{id}")
    public Map<String, Object> account(@PathVariable long id) {
        return jdbc.queryForMap("SELECT id, balance_cents, version FROM accounts WHERE id = ?", id);
    }

    @GetMapping("/stats")
    public Map<String, Long> stats() {
        return stats.snapshot();
    }

    /** Both accounts back to 100,000 cents, version 0, counters zeroed. */
    @PostMapping("/reset")
    public void reset() {
        jdbc.update("UPDATE accounts SET balance_cents = 100000, version = 0 WHERE id IN (1, 2)");
        stats.reset();
    }
}
