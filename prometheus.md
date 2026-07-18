## Prometheus
This tools scraps the matrix from the configured endpoint.

### Prometheus Config
```
global:
  scrape_interval: 5s

scrape_configs:
  - job_name: "webflux-app"

    metrics_path: "/actuator/prometheus"

    static_configs:
      - targets:
          - host.docker.internal:8080
```

### Prometheus Install
```
docker run \
    -p 9090:9090 \
    -v /Users/anujagrawal/projects/web-flux/.idea/monitoring/prometheus.yml:/etc/prometheus/prometheus.yml \
    prom/prometheus
```

### Prometheus UI
```
http://localhost:9090/
```


### Execute Queries
<br>Go to:
```
Graph
```
Try:

```
user_fetch_count_total
jvm_memory_used_bytes
process_cpu_usage
http_server_requests_seconds_count
```


### What Is Prometheus Actually Doing?

Every 5 seconds:
```
Prometheus
│
▼
GET http://host.docker.internal:8080/actuator/prometheus
```
Spring Boot returns:
```
user_fetch_count_total 13

active_users 4

jvm_memory_used_bytes 245MB

process_cpu_usage 0.34
```
Prometheus parses it and stores:
```
Time	user_fetch_count_total
10:00:00	10
10:00:05	13
10:00:10	15
```
Now Prometheus has a complete time series.

### where Prometheus stores data
No. Prometheus does not keep everything in RAM. It stores metrics primarily on disk in its own Time Series Database (TSDB), while using RAM as a cache for efficient querying and ingestion.

Prometheus uses its own embedded Time Series Database (TSDB), not MySQL or PostgreSQL. Metrics are scraped from applications, written to a write-ahead log, compacted into compressed time-series blocks on disk, and indexed for efficient querying. RAM is used for active series, indexing, and query execution, while historical data resides on disk.