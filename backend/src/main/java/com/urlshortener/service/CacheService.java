package com.urlshortener.service;

import com.urlshortener.config.AppConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {
    
    private final ReactiveRedisTemplate<String, String> redisTemplate;
    private final AppConfig appConfig;
    
    private static final String URL_CACHE_PREFIX = "url:";
    private static final String ANALYTICS_CACHE_PREFIX = "analytics:";
    private static final String RATE_LIMIT_PREFIX = "ratelimit:";
    
    /**
     * Cache URL mapping
     */
    public Mono<Boolean> cacheUrl(String shortCode, String originalUrl) {
        String key = URL_CACHE_PREFIX + shortCode;
        Duration ttl = Duration.ofSeconds(appConfig.getCache().getUrlTtlSeconds());
        
        return redisTemplate.opsForValue()
            .set(key, originalUrl, ttl)
            .doOnSuccess(result -> log.debug("Cached URL: {} -> {}", shortCode, originalUrl))
            .doOnError(error -> log.error("Failed to cache URL: {}", shortCode, error));
    }
    
    /**
     * Get cached URL
     */
    public Mono<String> getCachedUrl(String shortCode) {
        String key = URL_CACHE_PREFIX + shortCode;
        
        return redisTemplate.opsForValue()
            .get(key)
            .doOnSuccess(url -> {
                if (url != null) {
                    log.debug("Cache HIT for: {}", shortCode);
                } else {
                    log.debug("Cache MISS for: {}", shortCode);
                }
            });
    }
    
    /**
     * Cache hot URL with longer TTL
     */
    public Mono<Boolean> cacheHotUrl(String shortCode, String originalUrl) {
        String key = URL_CACHE_PREFIX + shortCode;
        Duration ttl = Duration.ofSeconds(appConfig.getCache().getHotUrlTtlSeconds());
        
        return redisTemplate.opsForValue()
            .set(key, originalUrl, ttl)
            .doOnSuccess(result -> log.debug("Cached HOT URL: {} -> {}", shortCode, originalUrl));
    }
    
    /**
     * Invalidate URL cache
     */
    public Mono<Boolean> invalidateUrl(String shortCode) {
        String key = URL_CACHE_PREFIX + shortCode;
        
        return redisTemplate.delete(key)
            .map(count -> count > 0)
            .doOnSuccess(result -> log.debug("Invalidated cache for: {}", shortCode));
    }
    
    /**
     * Cache analytics data
     */
    public Mono<Boolean> cacheAnalytics(String shortCode, String analyticsJson) {
        String key = ANALYTICS_CACHE_PREFIX + shortCode;
        Duration ttl = Duration.ofSeconds(appConfig.getCache().getAnalyticsTtlSeconds());
        
        return redisTemplate.opsForValue()
            .set(key, analyticsJson, ttl);
    }
    
    /**
     * Get cached analytics
     */
    public Mono<String> getCachedAnalytics(String shortCode) {
        String key = ANALYTICS_CACHE_PREFIX + shortCode;
        return redisTemplate.opsForValue().get(key);
    }
    
    /**
     * Increment click counter (for hot URLs detection)
     */
    public Mono<Long> incrementClickCount(String shortCode) {
        String key = "clicks:" + shortCode;
        
        return redisTemplate.opsForValue()
            .increment(key)
            .flatMap(count -> {
                // If clicks exceed threshold, mark as hot URL
                if (count > 100) {
                    return getCachedUrl(shortCode)
                        .flatMap(url -> {
                            if (url != null) {
                                return cacheHotUrl(shortCode, url).thenReturn(count);
                            }
                            return Mono.just(count);
                        });
                }
                return Mono.just(count);
            });
    }
    
    /**
     * Get rate limit key
     */
    public String getRateLimitKey(String identifier, String operation) {
        return RATE_LIMIT_PREFIX + operation + ":" + identifier;
    }
}
