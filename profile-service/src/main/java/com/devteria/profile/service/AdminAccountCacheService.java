package com.devteria.profile.service;

import com.devteria.profile.dto.response.AdminAccountPageResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdminAccountCacheService {

    private static final String LIST_VERSION_KEY = "admin:accounts:list:version";
    private static final String LIST_KEY_PREFIX = "admin:accounts:list:";
    private static final Duration LIST_TTL = Duration.ofMinutes(3);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public String buildListCacheKey(int page, int size, String sort, String keyword) {
        long version = getListVersion();
        String safeSort = normalize(sort, "username,asc");
        String safeKeyword = normalize(keyword, "");
        return LIST_KEY_PREFIX
                + "v" + version
                + ":p" + page
                + ":s" + size
                + ":sort:" + safeSort
                + ":q:" + safeKeyword;
    }

    public Optional<AdminAccountPageResponse> getCachedPage(String cacheKey) {
        String json = redisTemplate.opsForValue().get(cacheKey);
        if (json == null || json.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(objectMapper.readValue(json, AdminAccountPageResponse.class));
        } catch (Exception e) {
            redisTemplate.delete(cacheKey);
            return Optional.empty();
        }
    }

    public void cachePage(String cacheKey, AdminAccountPageResponse response) {
        try {
            String json = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(cacheKey, json, LIST_TTL);
        } catch (JsonProcessingException e) {
            // Cache write failure should not block the request.
        }
    }

    public long getListVersion() {
        String value = redisTemplate.opsForValue().get(LIST_VERSION_KEY);
        if (value == null || value.isBlank()) {
            redisTemplate.opsForValue().set(LIST_VERSION_KEY, "1", Duration.ofDays(365));
            return 1L;
        }
        return Long.parseLong(value);
    }

    public long bumpListVersion() {
        Long version = redisTemplate.opsForValue().increment(LIST_VERSION_KEY);
        if (version == null) {
            redisTemplate.opsForValue().set(LIST_VERSION_KEY, "1", Duration.ofDays(365));
            return 1L;
        }
        return version;
    }

    public void evictAfterMutation() {
        bumpListVersion();
    }

    private String normalize(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim().replaceAll("\\s+", "");
    }
}
