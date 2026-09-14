package com.ravan.orchestrix.common.security;

import com.ravan.orchestrix.common.config.OrchestrixProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final StringRedisTemplate redisTemplate;
    private final OrchestrixProperties properties;

    public RateLimitFilter(StringRedisTemplate redisTemplate, OrchestrixProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!properties.getRateLimit().isEnabled() || !request.getRequestURI().startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }
        String identity = clientIdentity(request);
        long windowBucket = Instant.now().getEpochSecond() / 60;
        String key = "rl:" + identity + ":" + windowBucket;
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofSeconds(65));
            }
            if (count != null && count > properties.getRateLimit().getRequestsPerMinute()) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setHeader("Retry-After", "60");
                response.setContentType("application/problem+json");
                response.getWriter().write("{\"type\":\"https://orchestrix.dev/problems/rate-limit-exceeded\"," +
                        "\"title\":\"Rate Limit Exceeded\",\"status\":429,\"detail\":\"Too many requests.\"}");
                return;
            }
        } catch (Exception ignored) {
        }
        filterChain.doFilter(request, response);
    }

    private String clientIdentity(HttpServletRequest request) {
        String apiKey = request.getHeader(properties.getSecurity().getApiKeyHeader());
        if (apiKey != null && !apiKey.isBlank()) {
            return "key:" + apiKey.hashCode();
        }
        String auth = request.getHeader("Authorization");
        if (auth != null && !auth.isBlank()) {
            return "auth:" + auth.hashCode();
        }
        return "ip:" + request.getRemoteAddr();
    }
}
