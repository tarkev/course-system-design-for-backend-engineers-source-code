package labs.saga;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.zaxxer.hikari.HikariDataSource;
import io.temporal.client.WorkflowOptions;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Runs the workflow on Temporal's in-memory test server, with the real activities against PostgreSQL. */
class CheckoutSagaTest {
    private static final String SKU = "TEST-SKU";
    private static HikariDataSource db;
    private static JdbcTemplate jdbc;
    private TestWorkflowEnvironment env;

    @BeforeAll
    static void connect() {
        db = Db.connect();
        jdbc = new JdbcTemplate(db);
        jdbc.update("INSERT INTO inventory VALUES (?, 1000000) ON CONFLICT DO NOTHING", SKU);
    }

    @AfterAll
    static void disconnect() {
        db.close();
    }

    @BeforeEach
    void startTestServer() {
        env = TestWorkflowEnvironment.newInstance();
        Worker worker = env.newWorker("checkout");
        worker.registerWorkflowImplementationTypes(CheckoutWorkflowImpl.class);
        worker.registerActivitiesImplementations(new ShopActivitiesImpl(db, 0));
        env.start();
    }

    @AfterEach
    void stopTestServer() {
        env.close();
    }

    private String checkout(String id, String address) {
        CheckoutWorkflow wf = env.getWorkflowClient().newWorkflowStub(CheckoutWorkflow.class,
                WorkflowOptions.newBuilder().setTaskQueue("checkout").setWorkflowId(id).build());
        return wf.checkout(new Order(id, SKU, 2, 2500, address, 60));   // the test server skips the hold
    }

    private static int available() {
        return jdbc.queryForObject("SELECT available FROM inventory WHERE sku = ?", Integer.class, SKU);
    }

    private static boolean flag(String sql, String id) {
        return jdbc.queryForObject(sql, Boolean.class, id);
    }

    @Test
    void aDeliverableOrderShipsAndKeepsItsStockAndPayment() {
        String id = UUID.randomUUID().toString();
        int before = available();
        assertEquals("shipped", checkout(id, "1 Main St"));
        assertEquals(before - 2, available());
        assertEquals(false, flag("SELECT released FROM reservations WHERE order_id = ?", id));
        assertEquals(false, flag("SELECT refunded FROM payments WHERE order_id = ?", id));
    }

    @Test
    void anUndeliverableOrderIsRefundedAndItsStockReleased() {
        String id = UUID.randomUUID().toString();
        int before = available();
        assertEquals("compensated", checkout(id, "nowhere"));
        assertEquals(before, available());
        assertEquals(true, flag("SELECT released FROM reservations WHERE order_id = ?", id));
        assertEquals(true, flag("SELECT refunded FROM payments WHERE order_id = ?", id));
    }

    @Test
    void reserveAndReleaseAreIdempotent() {
        ShopActivitiesImpl shop = new ShopActivitiesImpl(db, 0);
        String id = UUID.randomUUID().toString();
        int before = available();
        shop.reserve(id, SKU, 3);
        shop.reserve(id, SKU, 3);
        assertEquals(before - 3, available());
        shop.release(id);
        shop.release(id);
        assertEquals(before, available());
    }
}
