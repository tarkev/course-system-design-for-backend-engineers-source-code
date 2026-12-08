package labs.outbox;

import java.time.Duration;
import java.util.List;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Polls a batch, applies each event, then commits the batch's offsets. */
@Component
@ConditionalOnProperty(name = "app.role", havingValue = "payments")
public class PaymentConsumer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(PaymentConsumer.class);

    private final KafkaConsumer<String, String> consumer;
    private final PaymentProcessor processor;
    private final String topic;
    private final String mode;
    private final long processMillis;

    public PaymentConsumer(KafkaConsumer<String, String> consumer, JdbcTemplate jdbc, TransactionTemplate tx,
                           @Value("${app.topic}") String topic, @Value("${payment.mode}") String mode,
                           @Value("${payment.process-millis}") long processMillis) {
        this.consumer = consumer;
        this.processor = new PaymentProcessor(jdbc, tx);
        this.topic = topic;
        this.mode = mode;
        this.processMillis = processMillis;
    }

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        consumer.subscribe(List.of(topic));
        while (true) {
            ConsumerRecords<String, String> batch = consumer.poll(Duration.ofSeconds(1));
            if (batch.isEmpty()) {
                continue;
            }
            int skipped = 0;
            long first = -1;
            long last = -1;
            for (ConsumerRecord<String, String> record : batch) {
                OrderEvent event = OrderEvent.decode(record.value());
                if (mode.equals("idempotent")) {
                    skipped += processor.idempotent(event) ? 0 : 1;
                } else {
                    processor.naive(event);
                }
                Thread.sleep(processMillis);       // the work of a real payment
                first = first < 0 ? record.offset() : first;
                last = record.offset();
            }
            consumer.commitSync();                 // only now does Kafka learn the batch is done
            log.info("batch offsets {}-{}: {} records, {} duplicates skipped, committed",
                    first, last, batch.count(), skipped);
        }
    }
}
