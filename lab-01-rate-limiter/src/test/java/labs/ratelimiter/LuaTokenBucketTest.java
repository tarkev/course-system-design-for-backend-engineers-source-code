package labs.ratelimiter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

class LuaTokenBucketTest {
    private static LettuceConnectionFactory factory;
    private static TokenBucket bucket;

    @BeforeAll
    static void connect() {
        factory = new LettuceConnectionFactory(System.getenv().getOrDefault("REDIS_HOST", "localhost"), 6379);
        factory.afterPropertiesSet();
        factory.start();
        bucket = new LuaTokenBucket(new StringRedisTemplate(factory), 5, 10);
    }

    @AfterAll
    static void disconnect() {
        factory.destroy();
    }

    private static String newKey() {
        return "test:" + UUID.randomUUID();
    }

    @Test
    void allowsTheBurstThenRejects() {
        String key = newKey();
        for (int i = 0; i < 10; i++) {
            assertTrue(bucket.take(key, 1).allowed(), "request " + (i + 1));
        }
        Decision rejected = bucket.take(key, 1);
        assertFalse(rejected.allowed());
        assertTrue(rejected.retryAfterMillis() > 0 && rejected.retryAfterMillis() <= 200);
    }

    @Test
    void refillsAtTheRate() throws InterruptedException {
        String key = newKey();
        for (int i = 0; i < 10; i++) {
            bucket.take(key, 1);
        }
        Thread.sleep(1_000);
        int allowed = 0;
        for (int i = 0; i < 10; i++) {
            if (bucket.take(key, 1).allowed()) {
                allowed++;
            }
        }
        assertTrue(allowed == 5 || allowed == 6, "allowed " + allowed + " after one second");
    }

    @Test
    void concurrentRequestsNeverExceedTheLimit() throws Exception {
        String key = newKey();
        AtomicInteger allowed = new AtomicInteger();
        long start = System.nanoTime();
        try (ExecutorService pool = Executors.newFixedThreadPool(32)) {
            for (int i = 0; i < 500; i++) {
                pool.submit(() -> {
                    if (bucket.take(key, 1).allowed()) {
                        allowed.incrementAndGet();
                    }
                });
            }
        }
        double seconds = (System.nanoTime() - start) / 1e9;
        long limit = 10 + (long) Math.floor(5 * seconds);
        assertTrue(allowed.get() <= limit, allowed.get() + " allowed, limit " + limit);
    }

    @Test
    void keysAreIndependent() {
        String a = newKey();
        String b = newKey();
        for (int i = 0; i < 10; i++) {
            bucket.take(a, 1);
        }
        assertFalse(bucket.take(a, 1).allowed());
        assertEquals(9, bucket.take(b, 1).remaining());
    }
}
