package com.walmart.controller;

import io.micrometer.core.instrument.*;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Getter
@Slf4j
public class CustomMatrix {

    private final Counter suceessCounter;
    private final Counter failCounter;
    private final Timer timer;
    private final Map<Long, String> cache = new ConcurrentHashMap<>();
    private final DistributionSummary uploadSizeSummary;

    /**
     * Spring sees: MeterRegistry and injects both automatically.
     * No @Autowired required.
     */
    public CustomMatrix(MeterRegistry registry) {
        this.suceessCounter = registry.counter("user.fetch.count","status", "Success");
        this.failCounter = registry.counter("user.fetch.count","status", "failed");

        this.timer = registry.timer("user.fetch.latency");

        Gauge.builder("user.cache.size",
                        cache,
                        Map::size)
                .register(registry);


        this.uploadSizeSummary = DistributionSummary.builder("custom.upload.size.bytes")
                .description("Size of uploaded files")
                .baseUnit("bytes")
                .register(registry);

    }

}
