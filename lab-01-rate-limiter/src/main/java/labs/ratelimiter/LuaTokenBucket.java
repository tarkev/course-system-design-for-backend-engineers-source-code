package labs.ratelimiter;

import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/** Runs the whole read-refill-take-write cycle inside Redis, atomically. */
public class LuaTokenBucket implements TokenBucket {
    private static final RedisScript<List> SCRIPT =
            RedisScript.of(new ClassPathResource("scripts/token_bucket.lua"), List.class);

    private final StringRedisTemplate redis;
    private final double rate;
    private final int burst;

    public LuaTokenBucket(StringRedisTemplate redis, double rate, int burst) {
        this.redis = redis;
        this.rate = rate;
        this.burst = burst;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Decision take(String key, int cost) {
        List<Long> r = redis.execute(SCRIPT, List.of(key),
                Double.toString(rate), Integer.toString(burst), Integer.toString(cost));
        return new Decision(r.get(0) == 1, r.get(1), r.get(2));
    }
}
