package com.devteria.profile.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class RedisRateLimitService {

    private final StringRedisTemplate redisTemplate;

    @Value("${app.login-rate-limit.max-attempts:10}")
    private long maxAttempts;

    @Value("${app.login-rate-limit.window-seconds:60}")
    private long windowSeconds;

    public RateLimitDecision checkLoginAttempt(String clientKey) {
        String key = buildKey(clientKey);

        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
        }

        Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        long remaining = Math.max(0L, maxAttempts - (count == null ? 0L : count));
        long retryAfter = (ttl == null || ttl < 0) ? windowSeconds : ttl;

        boolean allowed = count != null && count <= maxAttempts;
        return new RateLimitDecision(allowed, remaining, retryAfter);
    }

    public long getMaxAttempts() {
        return maxAttempts;
    }

    private String buildKey(String clientKey) {
        return "login:rate:" + clientKey;
    }

    public record RateLimitDecision(boolean allowed, long remaining, long retryAfterSeconds) {
    }
}