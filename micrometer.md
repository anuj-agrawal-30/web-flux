## Micrometer
Micrometer is a metrics instrumentation library.
<br> Think of it as:
```
SLF4J : Logging
Micrometer : Metrics
```

### Without Micrometer

Suppose Prometheus asks your application:
```
GET /actuator/prometheus
```
Your application would have to generate something like:
```
# HELP user_fetch_count_total

# TYPE user_fetch_count_total counter

user_fetch_count_total 15

jvm_memory_used_bytes 123456789

process_cpu_usage 0.25
```
That means you would have to:

- Maintain counters
- Maintain gauges
- Format everything in Prometheus text format
- Expose an HTTP endpoint

That's a lot of work.




#### What is MeterRegistry?
Remember when we wrote:
```
registry.counter("user.fetch.count");
```
That registry is actually:
```
PrometheusMeterRegistry**
```
Spring Boot automatically creates it because you added:
```
micrometer-registry-prometheus
```
So internally:
```
    MeterRegistry
         ▲
         │
PrometheusMeterRegistry
```
Your code only knows about:
```
MeterRegistry
```
It doesn't care about Prometheus.


### What does Prometheus do?

Prometheus does not receive metrics pushed by Micrometer.

Instead:
```
Every 15 seconds (for example):

Prometheus
│
▼
GET /actuator/prometheus
```
Spring Boot receives the request.
<br> Micrometer formats all metrics into Prometheus format:
```
user_fetch_count_total 25

active_users 8

jvm_memory_used_bytes ...
```
Prometheus reads them.
<br> Stores them.
<br> Returns.

### Push vs Pull
Prometheus uses a: **Pull Model**
<br> Micrometer simply prepares the data.
<br> Prometheus pulls it.

**One-Line Mental Model**
<br> Think of it this way:

```
Your Code
      │
      ▼
Micrometer
(collects and formats metrics)
      │
      ▼
/actuator/prometheus
      │
      ▼
Prometheus
(scrapes and stores)
      │
      ▼
Grafana
(visualizes)
```
Whenever you create a metric, you're registering it with this registry.

                MeterRegistry
                     │
     ┌───────────────┼───────────────┐
     │               │               │
    Counter         Timer          Gauge
    │               │               │
    ▼               ▼               ▼
    Prometheus     Prometheus     Prometheus


Spring Boot automatically creates one for you.
<br>You do not instantiate it yourself.

❌ Don't do this:
<br>MeterRegistry registry = new PrometheusMeterRegistry(...);
<br> Spring Boot already has one.

**Note:** Notice that Prometheus naming converts dots (.) to underscores (_).

### Count
```
this.suceessCounter = registry.counter("user.fetch.count","status", "Success");
this.failCounter = registry.counter("user.fetch.count","status", "failed");
```
So on prometheus, you will see something like
```
user_fetch_count_total{status="Success"} 10.0
user_fetch_count_total{status="failed"} 10.0

customMatrix.getSuceessCounter().increment();
customMatrix.getFailCounter().increment();
```

### Timer
```
this.timer = registry.timer("user.fetch.latency");
customMatrix.getTimer().record(Duration.ofMillis(150));
```
### Gauge
A Gauge is different from a Counter.

- **Counter** → only goes up (requests served, errors, etc.)
- **Gauge** → represents the current value of something (queue size, active users, cache entries, etc.)
- 
**Note:** Unlike a Counter, which stores an accumulated value, a Gauge always reports the current value at the moment Prometheus scrapes it.

```
private final Map<Long, String> cache = new ConcurrentHashMap<>();

Gauge.builder("user.cache.size",
                cache,
                Map::size)
        .register(registry);
```

### DistributionSummary
Suppose your application receives file uploads.
<br> Each upload has a different size.
```
File 1 → 120 KB
File 2 → 450 KB
File 3 → 2 MB
File 4 → 800 KB
```
You want to monitor:
```
- Average upload size
- Total bytes uploaded
- Largest upload
- Distribution of upload sizes
```
A DistributionSummary records samples.
```
120
450
2048
800
```

```
private final DistributionSummary uploadSizeSummary;

uploadSizeSummary = DistributionSummary.builder("upload.size.bytes")
                .description("Size of uploaded files")
                .baseUnit("bytes")
                .register(registry);

uploadSizeSummary.record(file.length);

```