package com.github.seecret1.office_service.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class CitySearchMetrics {

    private final Counter requests;
    private final Timer duration;

    public CitySearchMetrics(MeterRegistry meterRegistry) {
        requests = Counter.builder("office.city.search.requests")
                .description("Number of city autocomplete requests")
                .register(meterRegistry);
        duration = Timer.builder("office.city.search.duration")
                .description("City autocomplete response time")
                .publishPercentileHistogram()
                .register(meterRegistry);
    }

    public <T> T record(Supplier<T> search) {
        requests.increment();
        return duration.record(search);
    }
}
