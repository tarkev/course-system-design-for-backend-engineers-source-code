package labs.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class SingleFlightTest {

    private static String slowLoad(AtomicInteger loads, String value) {
        loads.incrementAndGet();
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        return value;
    }

    @Test
    void concurrentMissesForOneKeyLoadOnce() throws Exception {
        SingleFlight<String, String> flight = new SingleFlight<>();
        AtomicInteger loads = new AtomicInteger();
        List<Future<String>> results = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(50)) {
            for (int i = 0; i < 50; i++) {
                results.add(pool.submit(() -> flight.load("k", () -> slowLoad(loads, "v"))));
            }
            for (Future<String> r : results) {
                assertEquals("v", r.get());
            }
        }
        assertEquals(1, loads.get());
    }

    @Test
    void differentKeysLoadSeparately() throws Exception {
        SingleFlight<String, String> flight = new SingleFlight<>();
        AtomicInteger loads = new AtomicInteger();
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<String> a = pool.submit(() -> flight.load("a", () -> slowLoad(loads, "A")));
            Future<String> b = pool.submit(() -> flight.load("b", () -> slowLoad(loads, "B")));
            assertEquals("A", a.get());
            assertEquals("B", b.get());
        }
        assertEquals(2, loads.get());
    }

    @Test
    void aFailedLoadIsNotCached() {
        SingleFlight<String, String> flight = new SingleFlight<>();
        assertThrows(IllegalStateException.class,
                () -> flight.load("k", () -> { throw new IllegalStateException("db down"); }));
        assertEquals("v", flight.load("k", () -> "v"));
    }
}
