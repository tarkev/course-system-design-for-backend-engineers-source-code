package labs.cache;

import java.time.Duration;
import java.util.List;
import java.util.function.LongFunction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class ProductCache {
    private static final Duration LOCK_EXPIRY = Duration.ofSeconds(2);
    private static final Duration POLL = Duration.ofMillis(25);

    private final StringRedisTemplate redis;
    private final ProductRepository repository;
    private final RedisLock lock;
    private final SingleFlight<Long, Product> singleFlight = new SingleFlight<>();
    private final String mode;
    private final Duration ttl;

    public ProductCache(StringRedisTemplate redis, ProductRepository repository,
                        @Value("${cache.mode}") String mode, @Value("${cache.ttl}") Duration ttl) {
        this.redis = redis;
        this.repository = repository;
        this.lock = new RedisLock(redis);
        this.mode = mode;
        this.ttl = ttl;
    }

    public Product get(long id) {
        String cached = redis.opsForValue().get(key(id));
        if (cached != null) {
            return Product.decode(cached);         // hit
        }
        LongFunction<Product> onMiss = switch (mode) {
            case "none" -> this::loadAndStore;
            case "singleflight" -> i -> singleFlight.load(i, () -> loadAndStore(i));
            case "lock" -> i -> singleFlight.load(i, () -> loadWithLock(i));
            default -> throw new IllegalStateException("cache.mode must be none, singleflight or lock");
        };
        return onMiss.apply(id);
    }

    public int warmAll() {
        List<Product> all = repository.loadAll();
        for (Product p : all) {
            redis.opsForValue().set(key(p.id()), p.encode(), ttl);
        }
        return all.size();
    }

    private Product loadAndStore(long id) {
        Product product = repository.load(id);
        redis.opsForValue().set(key(id), product.encode(), ttl);
        return product;
    }

    /** One loader across all instances; the others poll the cache until it is filled. */
    private Product loadWithLock(long id) {
        String lockKey = "lock:" + key(id);
        long deadline = System.nanoTime() + LOCK_EXPIRY.toNanos();
        while (System.nanoTime() < deadline) {
            String token = lock.tryAcquire(lockKey, LOCK_EXPIRY);
            if (token != null) {
                try {
                    String filled = redis.opsForValue().get(key(id));   // by the previous holder?
                    return filled != null ? Product.decode(filled) : loadAndStore(id);
                } finally {
                    lock.release(lockKey, token);
                }
            }
            sleep(POLL);
            String cached = redis.opsForValue().get(key(id));
            if (cached != null) {
                return Product.decode(cached);
            }
        }
        return loadAndStore(id);                   // the holder is stuck: load it ourselves
    }

    private static String key(long id) {
        return "product:" + id;
    }

    private static void sleep(Duration d) {
        try {
            Thread.sleep(d);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
