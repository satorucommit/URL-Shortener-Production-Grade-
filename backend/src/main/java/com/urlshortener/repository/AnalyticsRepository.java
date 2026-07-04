package com.urlshortener.repository;

import com.urlshortener.model.UrlAnalytics;
import org.springframework.data.cassandra.repository.Query;
import org.springframework.data.cassandra.repository.ReactiveCassandraRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

@Repository
public interface AnalyticsRepository extends ReactiveCassandraRepository<UrlAnalytics, String> {
    
    @Query("SELECT * FROM analytics WHERE short_code = ?0 LIMIT 100")
    Flux<UrlAnalytics> findByShortCode(String shortCode);
}
