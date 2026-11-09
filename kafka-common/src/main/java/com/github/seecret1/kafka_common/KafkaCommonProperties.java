package com.github.seecret1.kafka_common;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.time.Duration;

@Getter
@Setter
@ConfigurationProperties(prefix = "bank.kafka")
public class KafkaCommonProperties {

    private final Retention retention = new Retention();

    private final Producer producer = new Producer();

    @Getter
    @Setter
    public static class Retention {

        private Duration regular = Duration.ofDays(7);

        private Duration retry = Duration.ofDays(15);

        private Duration dlt = Duration.ofDays(100);

        public Duration get(KafkaTopicType type) {
            return switch (type) {
                case REGULAR -> regular;
                case RETRY -> retry;
                case DLT -> dlt;
            };
        }
    }

    @Getter
    @Setter
    public static class Producer {

        private String compressionType = "zstd";

        private DataSize batchSize = DataSize.ofKilobytes(512);

        private Duration linger = Duration.ofMillis(10);
    }
}
