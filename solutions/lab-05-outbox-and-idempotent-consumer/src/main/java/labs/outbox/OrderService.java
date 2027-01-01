package labs.outbox;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** Places orders and makes sure the "order placed" event reaches Kafka, in one of two ways. */
public class OrderService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final KafkaProducer<String, String> producer;
    private final String topic;
    private final double crashRate;

    public OrderService(JdbcTemplate jdbc, TransactionTemplate tx, KafkaProducer<String, String> producer,
                        @Value("${app.topic}") String topic, @Value("${order.crash-rate}") double crashRate) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.producer = producer;
        this.topic = topic;
        this.crashRate = crashRate;
    }

    /** Dual write: commit the order, then publish. Two systems, no shared transaction. */
    public long placeWithDualWrite(long amountCents) {
        long orderId = tx.execute(s -> insertOrder(amountCents));
        crashMaybe();
        OrderEvent event = new OrderEvent(UUID.randomUUID(), orderId, amountCents);
        try {
            producer.send(new ProducerRecord<>(topic, Long.toString(orderId), event.encode())).get();
        } catch (InterruptedException | ExecutionException e) {
            throw new IllegalStateException("publish failed", e);
        }
        return orderId;
    }

    /** Outbox: the order and its event commit together; the relay publishes the event later. */
    public long placeWithOutbox(long amountCents) {
        long orderId = tx.execute(s -> {
            long id = insertOrder(amountCents);
            OrderEvent event = new OrderEvent(UUID.randomUUID(), id, amountCents);
            jdbc.update("INSERT INTO outbox (event_id, payload) VALUES (?, ?)", event.eventId(), event.encode());
            return id;
        });
        crashMaybe();
        return orderId;
    }

    private long insertOrder(long amountCents) {
        return jdbc.queryForObject("INSERT INTO orders (amount_cents) VALUES (?) RETURNING id", Long.class, amountCents);
    }

    private void crashMaybe() {
        if (ThreadLocalRandom.current().nextDouble() < crashRate) {
            throw new SimulatedCrash();
        }
    }
}
