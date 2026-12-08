package labs.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zaxxer.hikari.HikariDataSource;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class OutboxAndIdempotencyTest {
    private static HikariDataSource dataSource;
    private static JdbcTemplate jdbc;
    private static TransactionTemplate tx;

    @BeforeAll
    static void connect() {
        dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/shop"));
        dataSource.setUsername("shop");
        dataSource.setPassword("shop");
        jdbc = new JdbcTemplate(dataSource);
        tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    @AfterAll
    static void disconnect() {
        dataSource.close();
    }

    private static OrderEvent newEvent() {
        return new OrderEvent(UUID.randomUUID(), ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE), 2500);
    }

    private static int charges(OrderEvent e) {
        return jdbc.queryForObject("SELECT count(*) FROM charges WHERE event_id = ?", Integer.class, e.eventId());
    }

    @Test
    void theOutboxRowCommitsWithTheOrder() {
        OrderService orders = new OrderService(jdbc, tx, null, "orders", 0);   // no Kafka needed
        long id = orders.placeWithOutbox(2500);
        String payload = jdbc.queryForObject(
                "SELECT payload FROM outbox WHERE payload LIKE ?", String.class, "%," + id + ",2500");
        assertEquals(id, OrderEvent.decode(payload).orderId());
    }

    @Test
    void theNaiveProcessorChargesARedeliveredEventTwice() {
        PaymentProcessor processor = new PaymentProcessor(jdbc, tx);
        OrderEvent e = newEvent();
        processor.naive(e);
        processor.naive(e);
        assertEquals(2, charges(e));
    }

    @Test
    void theIdempotentProcessorChargesOnce() {
        PaymentProcessor processor = new PaymentProcessor(jdbc, tx);
        OrderEvent e = newEvent();
        assertTrue(processor.idempotent(e));
        assertFalse(processor.idempotent(e));
        assertEquals(1, charges(e));
    }

    @Test
    void concurrentRedeliveriesChargeOnce() throws Exception {
        PaymentProcessor processor = new PaymentProcessor(jdbc, tx);
        OrderEvent e = newEvent();
        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            for (int i = 0; i < 10; i++) {
                pool.submit(() -> processor.idempotent(e));
            }
        }
        assertEquals(1, charges(e));
    }
}
