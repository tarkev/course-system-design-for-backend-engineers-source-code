package labs.slo;

import java.util.concurrent.ThreadLocalRandom;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** The "inventory service". It lives in the same app to keep the lab small; the call goes over HTTP. */
@RestController
public class InventoryController {
    private final FaultInjector faults;

    public InventoryController(FaultInjector faults) {
        this.faults = faults;
    }

    @GetMapping("/inventory/{sku}")
    public Stock check(@PathVariable String sku) throws InterruptedException {
        Thread.sleep(ThreadLocalRandom.current().nextInt(5, 25));   // normal work: 5-25 ms
        faults.maybeDelay();
        return new Stock(sku, 42);
    }

    public record Stock(String sku, int available) {
    }
}
