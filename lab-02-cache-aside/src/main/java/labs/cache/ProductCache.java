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
        // TODO (step 4): one loader across all instances.
        //  - Take "lock:" + key(id) with lock.tryAcquire(lockKey, LOCK_EXPIRY).
        //  - If you get it, read the cache once more: the previous holder may have filled it.
        //    If it is still empty, loadAndStore(id). Release the lock in a finally block.
        //  - If not, sleep(POLL), read the cache again, and return the value once it appears.
        //  - Give up after LOCK_EXPIRY and load it yourself, in case the holder died.
        return loadAndStore(id);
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
