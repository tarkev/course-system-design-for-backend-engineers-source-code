package labs.locking;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.zaxxer.hikari.HikariDataSource;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongConsumer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class LockingTest {
    private static HikariDataSource dataSource;
    private static JdbcTemplate jdbc;
    private static Deposits deposits;
    private static Transfers transfers;

    @BeforeAll
    static void connect() {
        dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/shop"));
        dataSource.setUsername("shop");
        dataSource.setPassword("shop");
        dataSource.setMaximumPoolSize(20);
        jdbc = new JdbcTemplate(dataSource);
        TransactionTemplate tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        deposits = new Deposits(jdbc, tx, new Stats());
        transfers = new Transfers(jdbc, tx);
    }

    @AfterAll
    static void disconnect() {
        dataSource.close();
    }

    private static long newAccount(long balance) {
        long id = ThreadLocalRandom.current().nextLong(1_000, Long.MAX_VALUE);
        jdbc.update("INSERT INTO accounts (id, balance_cents) VALUES (?, ?)", id, balance);
        return id;
    }

    private static long balance(long id) {
        return jdbc.queryForObject("SELECT balance_cents FROM accounts WHERE id = ?", Long.class, id);
    }

    /** 20 threads each make 50 deposits of 1 cent. */
    private static void depositConcurrently(LongConsumer deposit) throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(20)) {
            for (int t = 0; t < 20; t++) {
                pool.submit(() -> {
                    for (int i = 0; i < 50; i++) {
                        deposit.accept(1);
                    }
                    return null;
                });
            }
        }
    }

    @Test
    void forUpdateLosesNoDeposits() throws Exception {
        long id = newAccount(0);
        depositConcurrently(cents -> deposits.forUpdate(id, cents));
        assertEquals(1_000, balance(id));
    }

    @Test
    void optimisticLosesNoDeposits() throws Exception {
        long id = newAccount(0);
        depositConcurrently(cents -> deposits.optimistic(id, cents));
        assertEquals(1_000, balance(id));
    }

    @Test
    void transfersLockedByIdNeverDeadlock() throws Exception {
        long a = newAccount(10_000);
        long b = newAccount(10_000);
        try (ExecutorService pool = Executors.newFixedThreadPool(20)) {
            var results = new java.util.ArrayList<java.util.concurrent.Future<?>>();
            for (int t = 0; t < 20; t++) {
                boolean forward = t % 2 == 0;
                results.add(pool.submit(() -> {
                    for (int i = 0; i < 25; i++) {
                        if (forward) {
                            transfers.byId(a, b, 1);
                        } else {
                            transfers.byId(b, a, 1);
                        }
                    }
                    return null;
                }));
            }
            for (var r : results) {
                r.get();                           // rethrows a deadlock, if any
            }
        }
        assertEquals(10_000, balance(a));
        assertEquals(10_000, balance(b));
    }
}
