package labs.locking;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/** Counters for the last run: optimistic retries and deadlocks. */
@Component
public class Stats {
    final AtomicLong retries = new AtomicLong();
    final AtomicLong deadlocks = new AtomicLong();

    void reset() {
        retries.set(0);
        deadlocks.set(0);
    }

    Map<String, Long> snapshot() {
        return Map.of("retries", retries.get(), "deadlocks", deadlocks.get());
    }
}
