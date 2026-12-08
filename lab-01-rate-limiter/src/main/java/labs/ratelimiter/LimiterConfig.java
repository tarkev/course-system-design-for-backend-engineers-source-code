package labs.ratelimiter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class LimiterConfig {
    @Bean
    TokenBucket tokenBucket(StringRedisTemplate redis,
                            @Value("${limiter.mode}") String mode,
                            @Value("${limiter.rate}") double rate,
                            @Value("${limiter.burst}") int burst) {
        return switch (mode) {
            case "naive" -> new NaiveTokenBucket(redis, rate, burst);
            case "lua" -> new LuaTokenBucket(redis, rate, burst);
            default -> throw new IllegalArgumentException("limiter.mode must be naive or lua, not " + mode);
        };
    }
}
