package com.urlshortener.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppConfig {
    
    private UrlConfig url = new UrlConfig();
    private CacheConfig cache = new CacheConfig();
    private RateLimitConfig rateLimit = new RateLimitConfig();
    
    @Data
    public static class UrlConfig {
        private String baseUrl;
        private int shortCodeLength;
        private int defaultExpiryDays;
    }
    
    @Data
    public static class CacheConfig {
        private int urlTtlSeconds;
        private int hotUrlTtlSeconds;
        private int analyticsTtlSeconds;
    }
    
    @Data
    public static class RateLimitConfig {
        private RateLimitSettings shorten = new RateLimitSettings();
        private RateLimitSettings redirect = new RateLimitSettings();
        private RateLimitSettings analytics = new RateLimitSettings();
    }
    
    @Data
    public static class RateLimitSettings {
        private int requestsPerMinute;
        private int burst;
    }
}
