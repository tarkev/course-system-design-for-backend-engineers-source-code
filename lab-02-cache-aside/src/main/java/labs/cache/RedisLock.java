package labs.cache;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/** A lock with an expiry, shared by every instance: SET key token NX PX. */
public class RedisLock {
    private static final RedisScript<Long> RELEASE = RedisScript.of(
            "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) end return 0",
            Long.class);

    private final StringRedisTemplate redis;

    public RedisLock(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** Returns a token if the lock was taken, or null if someone else holds it. */
    public String tryAcquire(String key, Duration expiry) {
        String token = UUID.randomUUID().toString();
        Boolean ok = redis.opsForValue().setIfAbsent(key, token, expiry);
        return Boolean.TRUE.equals(ok) ? token : null;
    }

    /** Deletes the lock only if we still hold it; it may have expired and been taken by another. */
    public void release(String key, String token) {
        redis.execute(RELEASE, List.of(key), token);
    }
}
