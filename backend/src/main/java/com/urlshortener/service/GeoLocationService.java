package com.urlshortener.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class GeoLocationService {
    
    // Simplified geo-location mapping (in production, use MaxMind GeoIP2 or similar)
    private static final Map<String, String> IP_TO_COUNTRY = new HashMap<>();
    
    static {
        // Sample mappings for demonstration
        IP_TO_COUNTRY.put("127.0.0.1", "US");
        IP_TO_COUNTRY.put("localhost", "US");
    }
    
    /**
     * Get country from IP address
     */
    public String getCountry(String ipAddress) {
        if (ipAddress == null || ipAddress.isEmpty()) {
            return "Unknown";
        }
        
        // Simplified logic - in production use GeoIP2 database
        String country = IP_TO_COUNTRY.getOrDefault(ipAddress, detectCountryFromIP(ipAddress));
        log.debug("Detected country {} for IP {}", country, ipAddress);
        return country;
    }
    
    /**
     * Get city from IP address
     */
    public String getCity(String ipAddress) {
        if (ipAddress == null || ipAddress.isEmpty()) {
            return "Unknown";
        }
        
        // Simplified logic
        return "Unknown";
    }
    
    /**
     * Get region from IP address
     */
    public String getRegion(String ipAddress) {
        if (ipAddress == null || ipAddress.isEmpty()) {
            return "Unknown";
        }
        
        String country = getCountry(ipAddress);
        return mapCountryToRegion(country);
    }
    
    /**
     * Detect country from IP (simplified)
     */
    private String detectCountryFromIP(String ipAddress) {
        // In production, use GeoIP2 database
        // For now, simple heuristic based on IP ranges
        if (ipAddress.startsWith("192.168.") || ipAddress.startsWith("10.") || ipAddress.startsWith("172.")) {
            return "US"; // Private IPs default to US
        }
        
        // Parse first octet for simple geo-routing
        try {
            String[] parts = ipAddress.split("\\.");
            if (parts.length >= 1) {
                int firstOctet = Integer.parseInt(parts[0]);
                
                if (firstOctet >= 1 && firstOctet <= 100) {
                    return "US";
                } else if (firstOctet >= 101 && firstOctet <= 150) {
                    return "EU";
                } else if (firstOctet >= 151 && firstOctet <= 200) {
                    return "AS";
                } else {
                    return "US";
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse IP: {}", ipAddress);
        }
        
        return "Unknown";
    }
    
    /**
     * Map country to region for geo-routing
     */
    private String mapCountryToRegion(String country) {
        return switch (country) {
            case "US", "CA", "MX" -> "us-east";
            case "GB", "FR", "DE", "IT", "ES", "EU" -> "eu-west";
            case "IN", "CN", "JP", "KR", "AS" -> "ap-south";
            default -> "us-east";
        };
    }
    
    /**
     * Get location info
     */
    public LocationInfo getLocationInfo(String ipAddress) {
        return LocationInfo.builder()
            .country(getCountry(ipAddress))
            .city(getCity(ipAddress))
            .region(getRegion(ipAddress))
            .build();
    }
    
    @lombok.Data
    @lombok.Builder
    public static class LocationInfo {
        private String country;
        private String city;
        private String region;
    }
}
