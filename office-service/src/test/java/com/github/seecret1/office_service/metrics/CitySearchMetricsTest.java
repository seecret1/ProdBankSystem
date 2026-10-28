package com.github.seecret1.office_service.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CitySearchMetricsTest {

    @Test
    void recordsRequestCountAndDuration() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CitySearchMetrics metrics = new CitySearchMetrics(registry);

        String result = metrics.record(() -> "Moscow");

        assertThat(result).isEqualTo("Moscow");
        assertThat(registry.counter("office.city.search.requests").count()).isEqualTo(1);
        assertThat(registry.timer("office.city.search.duration").count()).isEqualTo(1);
    }
}
