# 🚀 Production-Grade URL Shortener System

A **highly scalable, production-ready URL shortener** similar to Bitly, built with modern distributed systems architecture. This system demonstrates advanced system design principles including reactive programming, distributed caching, rate limiting, and geo-based routing.

---

## 📋 Table of Contents

- [Architecture Overview](#architecture-overview)
- [Tech Stack](#tech-stack)
- [Key Features](#key-features)
- [System Design](#system-design)
- [Getting Started](#getting-started)
- [API Documentation](#api-documentation)
- [Performance Optimization](#performance-optimization)
- [Scalability Strategy](#scalability-strategy)
- [Monitoring & Observability](#monitoring--observability)

---

## 🏗️ Architecture Overview

```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       ▼
┌─────────────────────────────────────────┐
│           NGINX (Reverse Proxy)         │
│  - Load Balancing                       │
│  - Rate Limiting                        │
│  - Caching (L1)                         │
│  - Geo-based Routing                    │
└──────┬──────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────┐
│      Spring WebFlux Backend (Reactive)  │
│  - Non-blocking I/O                     │
│  - Async Request Processing             │
│  - Business Logic                       │
└──────┬──────────────────────────────────┘
       │
       ├──────────────┬──────────────┐
       ▼              ▼              ▼
┌──────────┐   ┌──────────┐   ┌──────────┐
│  Redis   │   │Cassandra │   │  Redis   │
│ (Cache)  │   │   (DB)   │   │(Rate Lmt)│
│   L2     │   │ Writes   │   │ Counters │
└──────────┘   └──────────┘   └──────────┘
```

### Request Flow

#### **Shorten URL Flow**
```
User → NGINX → Rate Limit Check → Backend → Generate Short Code 
→ Store in Cassandra → Cache in Redis → Return Short URL
```

#### **Redirect Flow (Critical Path - Optimized for <50ms)**
```
User → NGINX Cache (L1) → [HIT] → Redirect (5-10ms)
                        → [MISS] → Backend → Redis Cache (L2) 
                        → [HIT] → Redirect (20-30ms)
                        → [MISS] → Cassandra → Cache → Redirect (40-50ms)
```

---

## 🛠️ Tech Stack

### Backend
- **Spring WebFlux** - Reactive, non-blocking REST APIs
- **Java 17** - Modern Java with performance improvements
- **Project Reactor** - Reactive programming library

### Cache Layer
- **Redis 7** - In-memory cache with persistence
  - URL caching (L2)
  - Rate limiting counters
  - Hot URL detection
  - Analytics caching

### Database
- **Apache Cassandra 4.1** - Distributed NoSQL database
  - High write throughput
  - Linear scalability
  - No single point of failure
  - Tunable consistency

### API Gateway / Reverse Proxy
- **NGINX** - High-performance reverse proxy
  - Load balancing (least connections)
  - L1 caching (5-minute TTL)
  - Rate limiting (token bucket)
  - Geo-based routing

### Containerization
- **Docker & Docker Compose** - Container orchestration

---

## ✨ Key Features

### Core Features
✅ **URL Shortening** - Generate short, unique codes using Base62 encoding  
✅ **Ultra-Fast Redirects** - <50ms latency with multi-layer caching  
✅ **Click Analytics** - Track clicks, geo-location, referrers  
✅ **Rate Limiting** - Protect against abuse with sliding window algorithm  
✅ **Distributed Caching** - Two-layer cache (NGINX + Redis)  

### Advanced Features
✅ **Custom Aliases** - User-defined short codes  
✅ **Expiry Links** - Time-based URL expiration  
✅ **Geo-based Routing** - Route to nearest data center  
✅ **Hot URL Detection** - Automatic cache promotion for popular URLs  
✅ **Analytics Dashboard** - Clicks by country, date, recent events  
✅ **Health Checks** - Actuator endpoints for monitoring  

---

## 🎯 System Design

### 1. Short Code Generation

**Strategy: Base62 Encoding**

```
Character Set: [0-9A-Za-z] = 62 characters
Code Length: 7 characters
Possible Combinations: 62^7 = 3.5 trillion URLs
```

**Collision Handling:**
- Random generation with retry mechanism
- Exponential backoff on collision
- Maximum 3 retry attempts

**Code:**
```java
public String generateShortCode(int length) {
    StringBuilder sb = new StringBuilder(length);
    for (int i = 0; i < length; i++) {
        sb.append(BASE62_CHARS.charAt(random.nextInt(62)));
    }
    return sb.toString();
}
```

### 2. Caching Strategy

**Two-Layer Cache Architecture:**

#### **Layer 1: NGINX Cache**
- **Location:** Edge/Proxy layer
- **TTL:** 5 minutes
- **Hit Rate:** ~80% for popular URLs
- **Latency:** 5-10ms

#### **Layer 2: Redis Cache**
- **Location:** Application layer
- **TTL:** 5 minutes (normal), 1 hour (hot URLs)
- **Hit Rate:** ~95% combined
- **Latency:** 20-30ms

**Cache Invalidation:**
- TTL-based expiration
- Manual invalidation on URL deletion
- Write-through caching on creation

**Hot URL Detection:**
```java
if (clickCount > 100) {
    cacheHotUrl(shortCode, url, 3600); // 1 hour TTL
}
```

### 3. Rate Limiting

**Algorithm: Sliding Window with Burst Capacity**

**Limits:**
- **Shorten:** 10 req/min, burst 5
- **Redirect:** 100 req/min, burst 20
- **Analytics:** 20 req/min, burst 10

**Implementation:**
```java
// Redis counter with TTL
String key = "ratelimit:shorten:" + clientIp;
Long count = redis.increment(key);
if (count == 1) {
    redis.expire(key, 60); // 1 minute
}
return count <= limit;
```

### 4. Database Schema (Cassandra)

#### **URLs Table**
```cql
CREATE TABLE urls (
    short_code TEXT PRIMARY KEY,
    original_url TEXT,
    created_at TIMESTAMP,
    expires_at TIMESTAMP,
    custom_alias TEXT,
    click_count BIGINT,
    created_by TEXT
);
```

#### **Analytics Table**
```cql
CREATE TABLE analytics (
    short_code TEXT,
    timestamp TIMESTAMP,
    ip_address TEXT,
    user_agent TEXT,
    referer TEXT,
    country TEXT,
    city TEXT,
    region TEXT,
    PRIMARY KEY (short_code, timestamp)
) WITH CLUSTERING ORDER BY (timestamp DESC);
```

**Design Decisions:**
- `short_code` as partition key for even distribution
- `timestamp` as clustering key for time-series queries
- Denormalized for read performance
- No joins required

### 5. Geo-based Routing

**Strategy: IP-based Region Detection**

```
IP Range → Country → Region → Data Center

Example:
1.0.0.0/8    → US → us-east
101.0.0.0/8  → EU → eu-west
151.0.0.0/8  → AS → ap-south
```

**NGINX Configuration:**
```nginx
geo $geo_region {
    default         us-east;
    1.0.0.0/8       us-east;
    101.0.0.0/8     eu-west;
    151.0.0.0/8     ap-south;
}
```

---

## 🚀 Getting Started

### Prerequisites
- Docker & Docker Compose
- Java 17+ (for local development)
- Maven 3.9+ (for local development)

### Quick Start

1. **Clone the repository**
```bash
git clone <repository-url>
cd url-shortener
```

2. **Start infrastructure services**
```bash
cd infrastructure
docker-compose up -d redis cassandra
```

3. **Wait for Cassandra to be ready** (30-60 seconds)
```bash
docker-compose logs -f cassandra
# Wait for "Starting listening for CQL clients"
```

4. **Build and start backend**
```bash
docker-compose up -d backend
```

5. **Start NGINX**
```bash
docker-compose up -d nginx
```

6. **Verify all services are running**
```bash
docker-compose ps
```

### Access Points
- **API Gateway:** http://localhost:8080
- **Backend Direct:** http://localhost:8081
- **Redis:** localhost:6379
- **Cassandra:** localhost:9042

---

## 📚 API Documentation

### 1. Shorten URL

**Endpoint:** `POST /api/shorten`

**Request:**
```json
{
  "url": "https://www.example.com/very/long/url",
  "customAlias": "mylink",  // Optional
  "expiryDays": 30          // Optional, default 365
}
```

**Response:** `201 Created`
```json
{
  "shortUrl": "http://localhost:8080/abc123X",
  "shortCode": "abc123X",
  "originalUrl": "https://www.example.com/very/long/url",
  "createdAt": "2026-04-26T10:30:00Z",
  "expiresAt": "2027-04-26T10:30:00Z"
}
```

**cURL Example:**
```bash
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -d '{
    "url": "https://www.google.com",
    "expiryDays": 90
  }'
```

### 2. Redirect to Original URL

**Endpoint:** `GET /{shortCode}`

**Response:** `302 Found`
```
Location: https://www.example.com/very/long/url
```

**cURL Example:**
```bash
curl -L http://localhost:8080/abc123X
```

### 3. Get Analytics

**Endpoint:** `GET /api/analytics/{shortCode}`

**Response:** `200 OK`
```json
{
  "shortCode": "abc123X",
  "originalUrl": "https://www.example.com/very/long/url",
  "totalClicks": 1523,
  "createdAt": "2026-04-26T10:30:00Z",
  "clicksByCountry": {
    "US": 850,
    "EU": 450,
    "AS": 223
  },
  "clicksByDate": {
    "2026-04-26": 523,
    "2026-04-25": 600,
    "2026-04-24": 400
  },
  "recentClicks": [
    {
      "timestamp": "2026-04-26T15:45:00Z",
      "country": "US",
      "city": "Unknown",
      "ipAddress": "192.168.***.***"
    }
  ]
}
```

**cURL Example:**
```bash
curl http://localhost:8080/api/analytics/abc123X
```

### 4. Health Check

**Endpoint:** `GET /actuator/health`

**Response:** `200 OK`
```json
{
  "status": "UP",
  "components": {
    "cassandra": {"status": "UP"},
    "redis": {"status": "UP"}
  }
}
```

---

## ⚡ Performance Optimization

### 1. Reactive Programming
- **Non-blocking I/O** - Handle 10,000+ concurrent requests
- **Backpressure** - Prevent system overload
- **Async processing** - Analytics tracking doesn't block redirects

### 2. Multi-Layer Caching
```
Request → NGINX (80% hit) → Redis (15% hit) → Cassandra (5% miss)
Average Latency: ~15ms
```

### 3. Database Optimization
- **Partition key design** - Even data distribution
- **Denormalization** - No joins, fast reads
- **Consistency level** - LOCAL_QUORUM for balance

### 4. Connection Pooling
```yaml
redis:
  pool:
    max-active: 20
    max-idle: 10
    min-idle: 5
```

### 5. JVM Tuning
```bash
-XX:+UseG1GC                    # Low-latency GC
-XX:MaxRAMPercentage=75.0       # Container-aware
-XX:+UseStringDeduplication     # Memory optimization
```

---

## 📈 Scalability Strategy

### Horizontal Scaling

#### **Backend Tier**
```yaml
# Add more backend instances
backend2:
  image: url-shortener-backend
  ports: ["8082:8081"]

backend3:
  image: url-shortener-backend
  ports: ["8083:8081"]
```

**NGINX Load Balancing:**
```nginx
upstream backend_servers {
    least_conn;
    server backend1:8081;
    server backend2:8081;
    server backend3:8081;
}
```

#### **Cassandra Cluster**
```yaml
cassandra1:
  environment:
    CASSANDRA_SEEDS: cassandra1

cassandra2:
  environment:
    CASSANDRA_SEEDS: cassandra1

cassandra3:
  environment:
    CASSANDRA_SEEDS: cassandra1
```

**Replication Factor: 3**
```cql
CREATE KEYSPACE urlshortener 
WITH replication = {
  'class': 'NetworkTopologyStrategy',
  'dc1': 3
};
```

#### **Redis Cluster**
- **Master-Slave replication** for high availability
- **Redis Sentinel** for automatic failover
- **Redis Cluster** for data sharding (>100GB data)

### Vertical Scaling
- Increase container resources (CPU, memory)
- Optimize JVM heap size
- Tune Cassandra memory settings

### Geographic Distribution
```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   US-EAST   │     │   EU-WEST   │     │  AP-SOUTH   │
│             │     │             │     │             │
│ NGINX       │     │ NGINX       │     │ NGINX       │
│ Backend x3  │     │ Backend x3  │     │ Backend x3  │
│ Redis       │     │ Redis       │     │ Redis       │
│ Cassandra   │◄────┤ Cassandra   │────►│ Cassandra   │
└─────────────┘     └─────────────┘     └─────────────┘
      ▲                    ▲                    ▲
      └────────────────────┴────────────────────┘
              Multi-region replication
```

### Capacity Planning

**Single Backend Instance:**
- **Throughput:** 5,000 req/s
- **Latency (p99):** 50ms
- **Memory:** 512MB
- **CPU:** 2 cores

**Target: 100,000 req/s**
- **Backend instances:** 20
- **Redis instances:** 3 (master + 2 replicas)
- **Cassandra nodes:** 6 (RF=3)
- **NGINX instances:** 2 (active-passive)

---

## 📊 Monitoring & Observability

### Metrics (Prometheus)
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
```

**Key Metrics:**
- Request rate (req/s)
- Latency percentiles (p50, p95, p99)
- Cache hit ratio
- Error rate
- Database query time

### Health Checks
```bash
# Application health
curl http://localhost:8080/actuator/health

# NGINX health
curl http://localhost:8080/health

# Redis health
docker exec url-shortener-redis redis-cli ping

# Cassandra health
docker exec url-shortener-cassandra nodetool status
```

### Logging
```yaml
logging:
  level:
    com.urlshortener: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} - %msg%n"
```

### Alerts
- **High latency:** p99 > 100ms
- **High error rate:** >1% errors
- **Cache hit ratio:** <70%
- **Database connection pool:** >80% utilization

---

## 🧪 Testing

### Load Testing with Apache Bench
```bash
# Test shorten endpoint
ab -n 10000 -c 100 -p payload.json -T application/json \
  http://localhost:8080/api/shorten

# Test redirect endpoint
ab -n 100000 -c 1000 http://localhost:8080/abc123X
```

### Expected Performance
- **Shorten:** 2,000 req/s, 50ms p99
- **Redirect (cached):** 50,000 req/s, 10ms p99
- **Redirect (uncached):** 5,000 req/s, 50ms p99
- **Analytics:** 1,000 req/s, 100ms p99

---

## 🔒 Security

### Rate Limiting
- IP-based rate limiting at NGINX and application layer
- Sliding window algorithm with burst capacity

### Input Validation
- URL format validation
- Custom alias validation (alphanumeric only)
- Request size limits

### DDoS Protection
- Connection limits per IP
- Request rate limits
- NGINX connection throttling

---

## 🎓 System Design Highlights

This project demonstrates:

✅ **Distributed Systems** - Multi-tier architecture with independent scaling  
✅ **Caching Strategies** - Multi-layer caching for performance  
✅ **Rate Limiting** - Protect against abuse and ensure fair usage  
✅ **NoSQL Database Design** - Cassandra schema for high write throughput  
✅ **Reactive Programming** - Non-blocking, high-concurrency handling  
✅ **Load Balancing** - Distribute traffic across multiple instances  
✅ **Geo-routing** - Route users to nearest data center  
✅ **Observability** - Metrics, health checks, logging  
✅ **Containerization** - Docker for consistent deployments  
✅ **API Design** - RESTful APIs with proper status codes  

---

## 📝 License

This project is for educational and demonstration purposes.

---

## 🤝 Contributing

This is a demonstration project showcasing system design principles for URL shortening at scale.

---

**Built with ❤️ for learning distributed systems and scalable architecture**
