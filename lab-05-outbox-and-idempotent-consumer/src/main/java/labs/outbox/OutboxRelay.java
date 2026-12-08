package labs.outbox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Publishes unsent outbox rows in order, then marks them sent. At least once: see the lesson. */
@Component
@ConditionalOnProperty(name = "app.role", havingValue = "orders")
public class OutboxRelay {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final KafkaProducer<String, String> producer;
    private final String topic;

    public OutboxRelay(JdbcTemplate jdbc, TransactionTemplate tx, KafkaProducer<String, String> producer,
                       @Value("${app.topic}") String topic) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.producer = producer;
        this.topic = topic;
    }

    @Scheduled(fixedDelay = 100)
    public void relay() {
        tx.executeWithoutResult(s -> {
            List<Map<String, Object>> rows = jdbc.queryForList(
                    "SELECT id, payload FROM outbox WHERE sent_at IS NULL ORDER BY id LIMIT 500 FOR UPDATE SKIP LOCKED");
            List<Future<RecordMetadata>> sends = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                String payload = (String) row.get("payload");
                String key = OrderEvent.decode(payload).orderId() + "";
                sends.add(producer.send(new ProducerRecord<>(topic, key, payload)));
            }
            for (Future<RecordMetadata> send : sends) {
                try {
                    send.get();                    // every event acknowledged by Kafka...
                } catch (Exception e) {
                    throw new IllegalStateException("publish failed; rows stay unsent", e);
                }
            }
            for (Map<String, Object> row : rows) { // ...before any row is marked sent
                jdbc.update("UPDATE outbox SET sent_at = now() WHERE id = ?", row.get("id"));
            }
        });
    }
}
