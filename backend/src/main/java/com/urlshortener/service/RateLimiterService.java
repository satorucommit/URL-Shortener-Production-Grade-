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
public class RateLimiterService {
    
    private final ReactiveRedisTemplate<String, String> redisTemplate;
    private final CacheService cacheService;
    private final AppConfig appConfig;
    
    /**
     * Check if request is allowed using sliding window algorithm
     */
    public Mono<Boolean> isAllowed(String identifier, String operation) {
        String key = cacheService.getRateLimitKey(identifier, operation);
        
        AppConfig.RateLimitSettings settings = getRateLimitSettings(operation);
        int limit = settings.getRequestsPerMinute();
        
        return redisTemplate.opsForValue()
            .increment(key)
            .flatMap(count -> {
                if (count == 1) {
                    // First request, set expiry
                    return redisTemplate.expire(key, Duration.ofMinutes(1))
                        .thenReturn(true);
                }
                
                boolean allowed = count <= limit;
                if (!allowed) {
                    log.warn("Rate limit exceeded for {} on operation {}: {}/{}", 
                        identifier, operation, count, limit);
                }
                return Mono.just(allowed);
            })
            .onErrorResume(error -> {
                log.error("Rate limiter error for {}: {}", identifier, error.getMessage());
                // Fail open - allow request if Redis is down
                return Mono.just(true);
            });
    }
    
    /**
     * Check with burst capacity
     */
    public Mono<Boolean> isAllowedWithBurst(String identifier, String operation) {
        String key = cacheService.getRateLimitKey(identifier, operation);
        String burstKey = key + ":burst";
        
        AppConfig.RateLimitSettings settings = getRateLimitSettings(operation);
        int limit = settings.getRequestsPerMinute();
        int burst = settings.getBurst();
        
        return redisTemplate.opsForValue()
            .increment(key)
            .flatMap(count -> {
                if (count == 1) {
                    return redisTemplate.expire(key, Duration.ofMinutes(1))
                        .thenReturn(true);
                }
                
                if (count <= limit) {
                    return Mono.just(true);
                }
                
                // Check burst capacity
                return redisTemplate.opsForValue()
                    .increment(burstKey)
                    .flatMap(burstCount -> {
                        if (burstCount == 1) {
                            return redisTemplate.expire(burstKey, Duration.ofMinutes(1))
                                .thenReturn(burstCount <= burst);
                        }
                        return Mono.just(burstCount <= burst);
                    });
            })
            .onErrorResume(error -> {
                log.error("Rate limiter error: {}", error.getMessage());
                return Mono.just(true);
            });
    }
    
    /**
     * Get remaining requests
     */
    public Mono<Long> getRemainingRequests(String identifier, String operation) {
        String key = cacheService.getRateLimitKey(identifier, operation);
        AppConfig.RateLimitSettings settings = getRateLimitSettings(operation);
        int limit = settings.getRequestsPerMinute();
        
        return redisTemplate.opsForValue()
            .get(key)
            .map(count -> Math.max(0, limit - Long.parseLong(count)))
            .defaultIfEmpty((long) limit);
    }
    
    private AppConfig.RateLimitSettings getRateLimitSettings(String operation) {
        return switch (operation.toLowerCase()) {
            case "shorten" -> appConfig.getRateLimit().getShorten();
            case "redirect" -> appConfig.getRateLimit().getRedirect();
            case "analytics" -> appConfig.getRateLimit().getAnalytics();
            default -> appConfig.getRateLimit().getRedirect();
        };
    }
}
