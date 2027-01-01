package labs.ratelimiter;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class QuoteController {
    record Quote(String symbol, double price) {
    }

    @GetMapping("/quote")
    public Quote quote() {
        return new Quote("TRKV", 101.25);
    }
}
