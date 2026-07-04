package com.urlshortener.service;

import com.urlshortener.model.AnalyticsResponse;
import com.urlshortener.model.UrlAnalytics;
import com.urlshortener.repository.AnalyticsRepository;
import com.urlshortener.repository.UrlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsService {
    
    private final AnalyticsRepository analyticsRepository;
    private final UrlRepository urlRepository;
    private final GeoLocationService geoLocationService;
    
    /**
     * Track a click event
     */
    public Mono<Void> trackClick(String shortCode, String ipAddress, String userAgent, String referer) {
        GeoLocationService.LocationInfo location = geoLocationService.getLocationInfo(ipAddress);
        
        UrlAnalytics analytics = UrlAnalytics.builder()
            .shortCode(shortCode)
            .timestamp(Instant.now())
            .ipAddress(ipAddress)
            .userAgent(userAgent)
            .referer(referer)
            .country(location.getCountry())
            .city(location.getCity())
            .region(location.getRegion())
            .build();
        
        return analyticsRepository.save(analytics)
            .doOnSuccess(saved -> log.debug("Tracked click for {}: {}", shortCode, ipAddress))
            .doOnError(error -> log.error("Failed to track click for {}: {}", shortCode, error.getMessage()))
            .then();
    }
    
    /**
     * Get analytics for a short code
     */
    public Mono<AnalyticsResponse> getAnalytics(String shortCode) {
        return urlRepository.findById(shortCode)
            .flatMap(url -> 
                analyticsRepository.findByShortCode(shortCode)
                    .collectList()
                    .map(analyticsList -> buildAnalyticsResponse(url.getOriginalUrl(), shortCode, analyticsList))
            )
            .switchIfEmpty(Mono.error(new RuntimeException("Short code not found: " + shortCode)));
    }
    
    /**
     * Build analytics response from raw data
     */
    private AnalyticsResponse buildAnalyticsResponse(String originalUrl, String shortCode, 
                                                     List<UrlAnalytics> analyticsList) {
        
        // Count clicks by country
        Map<String, Long> clicksByCountry = analyticsList.stream()
            .collect(Collectors.groupingBy(
                UrlAnalytics::getCountry,
                Collectors.counting()
            ));
        
        // Count clicks by date
        Map<String, Long> clicksByDate = analyticsList.stream()
            .collect(Collectors.groupingBy(
                analytics -> LocalDate.ofInstant(analytics.getTimestamp(), ZoneId.systemDefault()).toString(),
                Collectors.counting()
            ));
        
        // Get recent clicks (last 10)
        List<AnalyticsResponse.ClickEvent> recentClicks = analyticsList.stream()
            .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
            .limit(10)
            .map(analytics -> AnalyticsResponse.ClickEvent.builder()
                .timestamp(analytics.getTimestamp())
                .country(analytics.getCountry())
                .city(analytics.getCity())
                .ipAddress(maskIpAddress(analytics.getIpAddress()))
                .build())
            .collect(Collectors.toList());
        
        Instant createdAt = analyticsList.isEmpty() ? 
            Instant.now() : 
            analyticsList.stream()
                .map(UrlAnalytics::getTimestamp)
                .min(Instant::compareTo)
                .orElse(Instant.now());
        
        return AnalyticsResponse.builder()
            .shortCode(shortCode)
            .originalUrl(originalUrl)
            .totalClicks((long) analyticsList.size())
            .createdAt(createdAt)
            .clicksByCountry(clicksByCountry)
            .clicksByDate(clicksByDate)
            .recentClicks(recentClicks)
            .build();
    }
    
    /**
     * Mask IP address for privacy (show only first 2 octets)
     */
    private String maskIpAddress(String ipAddress) {
        if (ipAddress == null || ipAddress.isEmpty()) {
            return "***.***.***";
        }
        
        String[] parts = ipAddress.split("\\.");
        if (parts.length == 4) {
            return parts[0] + "." + parts[1] + ".***.***";
        }
        
        return "***.***.***";
    }
}
