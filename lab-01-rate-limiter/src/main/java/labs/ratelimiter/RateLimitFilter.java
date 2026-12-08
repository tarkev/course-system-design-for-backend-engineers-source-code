package labs.ratelimiter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final TokenBucket bucket;
    private final boolean failOpen;

    public RateLimitFilter(TokenBucket bucket, @Value("${limiter.fail-open}") boolean failOpen) {
        this.bucket = bucket;
        this.failOpen = failOpen;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String apiKey = request.getHeader("X-Api-Key");
        if (apiKey == null || apiKey.isBlank()) {
            response.sendError(401, "X-Api-Key required");
            return;
        }
        Decision decision;
        try {
            decision = bucket.take("rl:" + apiKey, 1);
        } catch (DataAccessException e) {
            response.setHeader("RateLimit-Status", failOpen ? "fail-open" : "fail-closed");
            if (failOpen) {
                chain.doFilter(request, response);
            } else {
                response.sendError(503, "rate limiter unavailable");
            }
            return;
        }
        response.setHeader("RateLimit", "\"default\";a=" + decision.remaining() + ";w=1");
        if (decision.allowed()) {
            chain.doFilter(request, response);
        } else {
            response.setHeader("Retry-After", Long.toString((decision.retryAfterMillis() + 999) / 1000));
            response.sendError(429, "rate limited");
        }
    }
}
