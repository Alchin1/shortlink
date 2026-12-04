package com.alchin.shortlink.ratelimit;

import com.alchin.shortlink.auth.AuthUser;
import com.alchin.shortlink.common.JsonErrors;
import com.alchin.shortlink.config.AppProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * In-memory token-bucket rate limiting per client IP (or per user for signed-in link creation).
 * Runs after authentication so limits can depend on the caller. Suitable for a single instance;
 * a multi-instance deployment would back Bucket4j with Redis or Postgres instead.
 */
public class RateLimitFilter extends OncePerRequestFilter {
    private static final Pattern SHORT_CODE_PATH = Pattern.compile("^/[A-Za-z0-9_-]{3,32}$");
    private static final Pattern AUTH_PATH = Pattern.compile("^/api/auth/(login|register|token|forgot-password|reset-password|verify-email|verify-email/send)$");

    private final AppProperties.RateLimit limits;
    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .maximumSize(100_000)
            .expireAfterAccess(Duration.ofHours(2))
            .build();

    public RateLimitFilter(AppProperties.RateLimit limits) {
        this.limits = limits;
    }

    record Rule(String key, int capacity, Duration period) {}

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Rule rule = limits.enabled() ? ruleFor(request) : null;
        if (rule == null) {
            chain.doFilter(request, response);
            return;
        }
        Bucket bucket = buckets.get(rule.key(), k -> Bucket.builder()
                .addLimit(Bandwidth.builder().capacity(rule.capacity()).refillGreedy(rule.capacity(), rule.period()).build())
                .build());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        response.setHeader("X-RateLimit-Limit", String.valueOf(rule.capacity()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));
        if (probe.isConsumed()) {
            chain.doFilter(request, response);
            return;
        }
        long retryAfter = Math.max(1, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1);
        response.setHeader("Retry-After", String.valueOf(retryAfter));
        JsonErrors.write(response, HttpStatus.TOO_MANY_REQUESTS,
                "Too many requests. Please wait " + retryAfter + " seconds and try again.");
    }

    Rule ruleFor(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        String ip = request.getRemoteAddr();
        if ("POST".equals(method) && AUTH_PATH.matcher(path).matches()) {
            return new Rule("auth:" + ip, limits.authPerMinute(), Duration.ofMinutes(1));
        }
        if ("POST".equals(method) && path.startsWith("/api/unlock/")) {
            // Password guesses for protected links share the strict sign-in budget.
            return new Rule("unlock:" + ip, limits.authPerMinute(), Duration.ofMinutes(1));
        }
        if ("POST".equals(method) && "/api/links".equals(path)) {
            Long userId = currentUserId();
            return userId != null
                    ? new Rule("links:user:" + userId, limits.userLinksPerHour(), Duration.ofHours(1))
                    : new Rule("links:ip:" + ip, limits.anonymousLinksPerHour(), Duration.ofHours(1));
        }
        if (path.startsWith("/api/")) {
            return new Rule("api:" + ip, limits.apiPerMinute(), Duration.ofMinutes(1));
        }
        if ("GET".equals(method) && SHORT_CODE_PATH.matcher(path).matches()) {
            return new Rule("redirect:" + ip, limits.redirectsPerMinute(), Duration.ofMinutes(1));
        }
        return null;
    }

    private static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof AuthUser user ? user.id() : null;
    }
}
