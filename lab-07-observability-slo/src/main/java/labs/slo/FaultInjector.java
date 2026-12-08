package labs.slo;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Adds latency to a share of inventory calls, standing in for a slow dependency. */
@Component
@RestController
public class FaultInjector {
    private volatile int delayMillis;
    private volatile int percent;

    @PostMapping("/admin/latency")
    public Map<String, Integer> set(@RequestParam int ms, @RequestParam(defaultValue = "100") int percent) {
        this.delayMillis = ms;
        this.percent = percent;
        return Map.of("ms", ms, "percent", percent);
    }

    void maybeDelay() throws InterruptedException {
        if (delayMillis > 0 && ThreadLocalRandom.current().nextInt(100) < percent) {
            Thread.sleep(delayMillis);
        }
    }
}
