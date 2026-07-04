package com.urlshortener.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;
import org.springframework.data.cassandra.core.mapping.Table;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("analytics")
public class UrlAnalytics {
    
    @PrimaryKeyColumn(name = "short_code", ordinal = 0, type = PrimaryKeyType.PARTITIONED)
    private String shortCode;
    
    @PrimaryKeyColumn(name = "timestamp", ordinal = 1, type = PrimaryKeyType.CLUSTERED)
    private Instant timestamp;
    
    private String ipAddress;
    
    private String userAgent;
    
    private String referer;
    
    private String country;
    
    private String city;
    
    private String region;
}
