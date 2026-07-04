package com.urlshortener.service;

import com.urlshortener.config.AppConfig;
import com.urlshortener.model.ShortenRequest;
import com.urlshortener.model.ShortenResponse;
import com.urlshortener.model.Url;
import com.urlshortener.repository.UrlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class UrlService {
    
    private final UrlRepository urlRepository;
    private final CacheService cacheService;
    private final ShortCodeGenerator shortCodeGenerator;
    private final AppConfig appConfig;
    
    /**
     * Shorten a URL
     */
    public Mono<ShortenResponse> shortenUrl(ShortenRequest request) {
        log.info("Shortening URL: {}", request.getUrl());
        
        // Use custom alias if provided, otherwise generate
        String shortCode = request.getCustomAlias() != null && !request.getCustomAlias().isEmpty() 
            ? request.getCustomAlias() 
            : generateUniqueShortCode();
        
        // Calculate expiry
        int expiryDays = request.getExpiryDays() != null 
            ? request.getExpiryDays() 
            : appConfig.getUrl().getDefaultExpiryDays();
        
        Instant expiresAt = Instant.now().plus(Duration.ofDays(expiryDays));
        
        // Create URL entity
        Url url = Url.builder()
            .shortCode(shortCode)
            .originalUrl(request.getUrl())
            .createdAt(Instant.now())
            .expiresAt(expiresAt)
            .customAlias(request.getCustomAlias())
            .clickCount(0L)
            .build();
        
        // Check if custom alias already exists
        if (request.getCustomAlias() != null && !request.getCustomAlias().isEmpty()) {
            return urlRepository.findById(shortCode)
                .flatMap(existing -> Mono.<ShortenResponse>error(
                    new RuntimeException("Custom alias already exists: " + shortCode)))
                .switchIfEmpty(saveUrlAndCache(url));
        }
        
        return saveUrlAndCache(url);
    }
    
    /**
     * Get original URL by short code
     */
    public Mono<String> getOriginalUrl(String shortCode) {
        log.debug("Getting original URL for: {}", shortCode);
        
        // Try cache first
        return cacheService.getCachedUrl(shortCode)
            .switchIfEmpty(
                // Cache miss - fetch from database
                urlRepository.findById(shortCode)
                    .flatMap(url -> {
                        // Check if expired
                        if (url.getExpiresAt() != null && url.getExpiresAt().isBefore(Instant.now())) {
                            log.warn("URL expired: {}", shortCode);
                            return Mono.error(new RuntimeException("URL has expired"));
                        }
                        
                        // Cache the URL
                        return cacheService.cacheUrl(shortCode, url.getOriginalUrl())
                            .thenReturn(url.getOriginalUrl());
                    })
                    .switchIfEmpty(Mono.error(new RuntimeException("Short code not found: " + shortCode)))
            );
    }
    
    /**
     * Increment click count
     */
    public Mono<Void> incrementClickCount(String shortCode) {
        return urlRepository.findById(shortCode)
            .flatMap(url -> {
                url.setClickCount(url.getClickCount() + 1);
                return urlRepository.save(url);
            })
            .then(cacheService.incrementClickCount(shortCode))
            .then()
            .doOnSuccess(v -> log.debug("Incremented click count for: {}", shortCode))
            .doOnError(error -> log.error("Failed to increment click count: {}", error.getMessage()));
    }
    
    /**
     * Delete a short URL
     */
    public Mono<Void> deleteUrl(String shortCode) {
        return urlRepository.deleteById(shortCode)
            .then(cacheService.invalidateUrl(shortCode).then())
            .doOnSuccess(v -> log.info("Deleted URL: {}", shortCode));
    }
    
    /**
     * Generate unique short code with retry
     */
    private String generateUniqueShortCode() {
        return shortCodeGenerator.generateShortCode(appConfig.getUrl().getShortCodeLength());
    }
    
    /**
     * Save URL and cache it
     */
    private Mono<ShortenResponse> saveUrlAndCache(Url url) {
        return urlRepository.save(url)
            .retryWhen(Retry.backoff(3, Duration.ofMillis(100))
                .filter(throwable -> throwable.getMessage().contains("already exists"))
                .doBeforeRetry(signal -> {
                    // Generate new short code on collision
                    url.setShortCode(generateUniqueShortCode());
                    log.debug("Collision detected, retrying with new code: {}", url.getShortCode());
                }))
            .flatMap(savedUrl -> 
                cacheService.cacheUrl(savedUrl.getShortCode(), savedUrl.getOriginalUrl())
                    .thenReturn(buildShortenResponse(savedUrl))
            )
            .doOnSuccess(response -> log.info("Created short URL: {} -> {}", 
                response.getShortCode(), response.getOriginalUrl()))
            .doOnError(error -> log.error("Failed to shorten URL: {}", error.getMessage()));
    }
    
    /**
     * Build shorten response
     */
    private ShortenResponse buildShortenResponse(Url url) {
        String shortUrl = appConfig.getUrl().getBaseUrl() + "/" + url.getShortCode();
        
        return ShortenResponse.builder()
            .shortUrl(shortUrl)
            .shortCode(url.getShortCode())
            .originalUrl(url.getOriginalUrl())
            .createdAt(url.getCreatedAt())
            .expiresAt(url.getExpiresAt())
            .build();
    }
}
