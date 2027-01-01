package labs.cache;

import java.util.Map;
import java.util.Set;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProductController {
    private final ProductCache cache;
    private final StringRedisTemplate redis;

    public ProductController(ProductCache cache, StringRedisTemplate redis) {
        this.cache = cache;
        this.redis = redis;
    }

    @GetMapping("/products/{id}")
    public Product product(@PathVariable long id) {
        return cache.get(id);
    }

    @GetMapping("/stats")
    public Map<String, Long> stats() {
        String loads = redis.opsForValue().get(ProductRepository.LOADS);
        return Map.of("dbLoads", loads == null ? 0 : Long.parseLong(loads));
    }

    /** Empties the cache and zeroes the counter: every run starts cold. */
    @PostMapping("/stats/reset")
    public void reset() {
        redis.execute((RedisCallback<Void>) c -> {
            c.serverCommands().flushDb();
            return null;
        });
    }

    /** Drops every cached product, as a restart of the cache would, but keeps the counter. */
    @PostMapping("/cache/flush")
    public Map<String, Long> flush() {
        Set<String> keys = redis.keys("product:*");
        long removed = keys.isEmpty() ? 0 : redis.delete(keys);
        return Map.of("removed", removed);
    }

    /** Loads every product in one cheap query and writes them all: warming before traffic. */
    @PostMapping("/cache/warm")
    public Map<String, Integer> warm() {
        return Map.of("warmed", cache.warmAll());
    }
}
