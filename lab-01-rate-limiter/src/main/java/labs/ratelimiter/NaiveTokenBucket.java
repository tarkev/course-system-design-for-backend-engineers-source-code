package labs.ratelimiter;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Reads the bucket, computes in Java, writes it back: three round trips, not atomic. */
public class NaiveTokenBucket implements TokenBucket {
    private final StringRedisTemplate redis;
    private final double rate;
    private final int burst;

    public NaiveTokenBucket(StringRedisTemplate redis, double rate, int burst) {
        this.redis = redis;
        this.rate = rate;
        this.burst = burst;
    }

    @Override
    public Decision take(String key, int cost) {
        List<Object> state = redis.opsForHash().multiGet(key, List.of("tokens", "ts"));
        long now = System.currentTimeMillis();
        double tokens = state.get(0) == null ? burst : Double.parseDouble((String) state.get(0));
        long ts = state.get(1) == null ? now : Long.parseLong((String) state.get(1));
        tokens = Math.min(burst, tokens + (now - ts) * rate / 1000);
        boolean allowed = tokens >= cost;
        if (allowed) {
            tokens -= cost;
        }
        redis.opsForHash().putAll(key, Map.of("tokens", Double.toString(tokens), "ts", Long.toString(now)));
        redis.expire(key, Duration.ofMillis((long) Math.ceil(burst / rate * 1000) + 1000));
        long wait = allowed ? 0 : (long) Math.ceil((cost - tokens) * 1000 / rate);
        return new Decision(allowed, (long) Math.floor(tokens), wait);
    }
}
