package com.urlshortener.controller;

import com.urlshortener.model.AnalyticsResponse;
import com.urlshortener.model.ShortenRequest;
import com.urlshortener.model.ShortenResponse;
import com.urlshortener.service.AnalyticsService;
import com.urlshortener.service.RateLimiterService;
import com.urlshortener.service.UrlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.net.URI;

@Slf4j
@RestController
@RequiredArgsConstructor
public class UrlShortenerController {
    
    private final UrlService urlService;
    private final AnalyticsService analyticsService;
    private final RateLimiterService rateLimiterService;
    
    /**
     * Shorten URL endpoint
     * POST /api/shorten
     */
    @PostMapping("/api/shorten")
    public Mono<ResponseEntity<ShortenResponse>> shortenUrl(
            @Valid @RequestBody ShortenRequest request,
            ServerHttpRequest httpRequest) {
        
        String clientIp = getClientIp(httpRequest);
        
        return rateLimiterService.isAllowedWithBurst(clientIp, "shorten")
            .flatMap(allowed -> {
                if (!allowed) {
                    return Mono.error(new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS, 
                        "Rate limit exceeded. Please try again later."));
                }
                
                return urlService.shortenUrl(request)
                    .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response))
                    .doOnSuccess(response -> log.info("Shortened URL from IP {}: {}", 
                        clientIp, request.getUrl()));
            })
            .onErrorResume(error -> {
                log.error("Error shortening URL: {}", error.getMessage());
                if (error instanceof ResponseStatusException) {
                    return Mono.error(error);
                }
                return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, 
                    "Failed to shorten URL: " + error.getMessage()));
            });
    }
    
    /**
     * Redirect endpoint
     * GET /{shortCode}
     */
    @GetMapping("/{shortCode}")
    public Mono<ResponseEntity<Void>> redirect(
            @PathVariable String shortCode,
            ServerHttpRequest httpRequest) {
        
        String clientIp = getClientIp(httpRequest);
        String userAgent = getUserAgent(httpRequest);
        String referer = getReferer(httpRequest);
        
        return rateLimiterService.isAllowedWithBurst(clientIp, "redirect")
            .<ResponseEntity<Void>>flatMap(allowed -> {
                if (!allowed) {
                    return Mono.error(new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS, 
                        "Rate limit exceeded"));
                }
                
                return urlService.getOriginalUrl(shortCode)
                    .map(originalUrl -> {
                        // Track analytics asynchronously (fire and forget)
                        analyticsService.trackClick(shortCode, clientIp, userAgent, referer)
                            .subscribe();
                        
                        // Increment click count asynchronously
                        urlService.incrementClickCount(shortCode)
                            .subscribe();
                        
                        log.debug("Redirected {} to original URL", shortCode);
                        
                        // Return redirect response
                        return ResponseEntity
                            .<Void>status(HttpStatus.FOUND)
                            .location(URI.create(originalUrl))
                            .build();
                    });
            })
            .onErrorResume(error -> {
                log.error("Error redirecting {}: {}", shortCode, error.getMessage());
                ResponseStatusException exception = error instanceof ResponseStatusException 
                    ? (ResponseStatusException) error 
                    : new ResponseStatusException(HttpStatus.NOT_FOUND, "Short URL not found or expired");
                return Mono.error(exception);
            });
    }
    
    /**
     * Get analytics endpoint
     * GET /api/analytics/{shortCode}
     */
    @GetMapping("/api/analytics/{shortCode}")
    public Mono<ResponseEntity<AnalyticsResponse>> getAnalytics(
            @PathVariable String shortCode,
            ServerHttpRequest httpRequest) {
        
        String clientIp = getClientIp(httpRequest);
        
        return rateLimiterService.isAllowed(clientIp, "analytics")
            .flatMap(allowed -> {
                if (!allowed) {
                    return Mono.error(new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS, 
                        "Rate limit exceeded"));
                }
                
                return analyticsService.getAnalytics(shortCode)
                    .map(ResponseEntity::ok)
                    .doOnSuccess(response -> log.debug("Retrieved analytics for {}", shortCode));
            })
            .onErrorResume(error -> {
                log.error("Error getting analytics for {}: {}", shortCode, error.getMessage());
                if (error instanceof ResponseStatusException) {
                    return Mono.error(error);
                }
                return Mono.error(new ResponseStatusException(
                    HttpStatus.NOT_FOUND, 
                    "Analytics not found for short code"));
            });
    }
    
    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public Mono<ResponseEntity<String>> health() {
        return Mono.just(ResponseEntity.ok("OK"));
    }
    
    /**
     * Extract client IP from request
     */
    private String getClientIp(ServerHttpRequest request) {
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        String xRealIp = request.getHeaders().getFirst("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        
        if (request.getRemoteAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }
        
        return "unknown";
    }
    
    /**
     * Extract user agent from request
     */
    private String getUserAgent(ServerHttpRequest request) {
        String userAgent = request.getHeaders().getFirst("User-Agent");
        return userAgent != null ? userAgent : "unknown";
    }
    
    /**
     * Extract referer from request
     */
    private String getReferer(ServerHttpRequest request) {
        String referer = request.getHeaders().getFirst("Referer");
        return referer != null ? referer : "direct";
    }
}
