package com.shortener.url.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class CacheService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final long CACHE_TTL_HOURS = 24; // храним в кэше 24 часа

    // Сохраняем URL в кэш
    public void cacheUrl(String shortCode, String originalUrl) {
        try {
            redisTemplate.opsForValue().set(
                    shortCode,
                    originalUrl,
                    CACHE_TTL_HOURS,
                    TimeUnit.HOURS
            );
            log.debug("Cached URL for code: {}", shortCode);
        } catch (Exception e) {
            log.error("Failed to cache URL for code: {}", shortCode, e);
        }
    }

    // Получаем URL из кэша
    public String getCachedUrl(String shortCode) {
        try {
            return redisTemplate.opsForValue().get(shortCode);
        } catch (Exception e) {
            log.error("Failed to get cached URL for code: {}", shortCode, e);
            return null;
        }
    }

    // Удаляем из кэша
    public void evictFromCache(String shortCode) {
        try {
            redisTemplate.delete(shortCode);
            log.debug("Evicted from cache: {}", shortCode);
        } catch (Exception e) {
            log.error("Failed to evict from cache: {}", shortCode, e);
        }
    }
}