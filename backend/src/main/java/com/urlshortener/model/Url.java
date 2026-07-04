package com.urlshortener.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("urls")
public class Url {
    
    @PrimaryKey
    private String shortCode;
    
    private String originalUrl;
    
    private Instant createdAt;
    
    private Instant expiresAt;
    
    private String customAlias;
    
    private Long clickCount;
    
    private String createdBy;
}
