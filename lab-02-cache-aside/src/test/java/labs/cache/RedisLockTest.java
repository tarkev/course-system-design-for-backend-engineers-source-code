package labs.cache;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

class RedisLockTest {
    private static LettuceConnectionFactory factory;
    private static RedisLock lock;

    @BeforeAll
    static void connect() {
        factory = new LettuceConnectionFactory(System.getenv().getOrDefault("REDIS_HOST", "localhost"), 6379);
        factory.afterPropertiesSet();
        factory.start();
        lock = new RedisLock(new StringRedisTemplate(factory));
    }

    @AfterAll
    static void disconnect() {
        factory.destroy();
    }

    @Test
    void onlyOneHolderAtATime() {
        String key = "lock:test:" + UUID.randomUUID();
        String token = lock.tryAcquire(key, Duration.ofSeconds(5));
        assertNotNull(token);
        assertNull(lock.tryAcquire(key, Duration.ofSeconds(5)));
        lock.release(key, token);
        assertNotNull(lock.tryAcquire(key, Duration.ofSeconds(5)));
    }

    @Test
    void releaseWithAnotherTokenKeepsTheLock() {
        String key = "lock:test:" + UUID.randomUUID();
        assertNotNull(lock.tryAcquire(key, Duration.ofSeconds(5)));
        lock.release(key, "not-my-token");
        assertNull(lock.tryAcquire(key, Duration.ofSeconds(5)));
    }

    @Test
    void anExpiredLockCanBeTaken() throws InterruptedException {
        String key = "lock:test:" + UUID.randomUUID();
        assertNotNull(lock.tryAcquire(key, Duration.ofMillis(200)));
        Thread.sleep(300);
        assertNotNull(lock.tryAcquire(key, Duration.ofSeconds(5)));
    }
}
