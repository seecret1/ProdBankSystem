package com.github.seecret1.order_service.kafka.producer.impl;

import com.github.seecret1.kafka_common.metrics.KafkaProducerDecorator;
import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.kafka.producer.OrderInnerRequestKafkaProducerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderInnerCreditRequestKafkaProducerServiceImpl implements OrderInnerRequestKafkaProducerService<OrderCreditDto> {

    private final KafkaProperties kafkaProperties;

    private final RetryTemplate kafkaRetryTemplate;

    private final KafkaTemplate<String, OrderCreditDto> kafkaTemplate;

    private final KafkaProducerDecorator kafkaProducerDecorator;

    @Override
    public void sendNoWait(OrderCreditDto dto) {
        logging(dto);
        ProducerRecord<String, OrderCreditDto> record = getRecord(kafkaProperties.getInnerCreditTopic(), dto);
        kafkaProducerDecorator.send(kafkaTemplate, record);
    }

    @Override
    public void sendWithWait(OrderCreditDto dto) {
        kafkaRetryTemplate.execute(context -> {
            try {
                logging(dto);

                ProducerRecord<String, OrderCreditDto> record =
                        getRecord(kafkaProperties.getInnerCreditTopic(), dto);
                kafkaProducerDecorator.send(kafkaTemplate, record)
                        .get(kafkaProperties.getTimeoutSeconds(), TimeUnit.SECONDS);
                return null;

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Failed to send message to Kafka", e);
                throw new IllegalStateException("Interrupted while waiting for Kafka send", e);
            } catch (ExecutionException | TimeoutException ex) {
                log.error("Failed to send request to Kafka", ex);
                throw new RuntimeException("Failed to send request to Kafka", ex);
            }
        });
    }

    private ProducerRecord<String, OrderCreditDto> getRecord(String topic, OrderCreditDto message) {
        return new ProducerRecord<>(topic, message.getTraceId(), message);
    }

    private static void logging(OrderCreditDto message) {
        log.debug("Response sent to Kafka: traceId={}, creditId={}, userId={}, createdAt={}",
                message.getTraceId(), message.getCreditId(),
                message.getUserId(), message.getCreatedAt());
    }
}
