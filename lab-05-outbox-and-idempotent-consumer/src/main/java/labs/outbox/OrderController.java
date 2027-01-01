package labs.outbox;

import java.util.Map;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "app.role", havingValue = "orders")
public class OrderController {
    private final OrderService orders;
    private final String mode;

    public OrderController(JdbcTemplate jdbc, TransactionTemplate tx, KafkaProducer<String, String> producer,
                           @Value("${app.topic}") String topic, @Value("${order.crash-rate}") double crashRate,
                           @Value("${order.mode}") String mode) {
        this.orders = new OrderService(jdbc, tx, producer, topic, crashRate);
        this.mode = mode;
    }

    @PostMapping("/orders")
    public Map<String, Long> place(@RequestParam long amountCents) {
        long id = switch (mode) {
            case "dual-write" -> orders.placeWithDualWrite(amountCents);
            case "outbox" -> orders.placeWithOutbox(amountCents);
            default -> throw new IllegalStateException("order.mode must be dual-write or outbox");
        };
        return Map.of("orderId", id);
    }

    @ExceptionHandler(SimulatedCrash.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Map<String, String> crashed(SimulatedCrash e) {
        return Map.of("error", e.getMessage());
    }
}
