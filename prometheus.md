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
