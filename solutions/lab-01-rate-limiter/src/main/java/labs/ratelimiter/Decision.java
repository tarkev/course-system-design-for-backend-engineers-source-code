package labs.ratelimiter;

/** The result of asking a bucket for tokens. */
public record Decision(boolean allowed, long remaining, long retryAfterMillis) {
}
