package labs.ratelimiter;

/** A token bucket per key: up to burst tokens, refilled at rate tokens a second. */
public interface TokenBucket {
    Decision take(String key, int cost);
}
