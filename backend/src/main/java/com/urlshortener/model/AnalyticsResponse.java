package com.urlshortener.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsResponse {
    
    private String shortCode;
    
    private String originalUrl;
    
    private Long totalClicks;
    
    private Instant createdAt;
    
    private Map<String, Long> clicksByCountry;
    
    private Map<String, Long> clicksByDate;
    
    private List<ClickEvent> recentClicks;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ClickEvent {
        private Instant timestamp;
        private String country;
        private String city;
        private String ipAddress;
    }
}
