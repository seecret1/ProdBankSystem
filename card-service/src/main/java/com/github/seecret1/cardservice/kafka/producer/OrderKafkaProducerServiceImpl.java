package com.github.seecret1.cardservice.kafka.producer;

import com.github.seecret1.cardservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.cardservice.dto.order.message.OrderCardDto;
import com.github.seecret1.cardservice.metric.kafka.KafkaProducerDecorator;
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
public class OrderKafkaProducerServiceImpl implements OrderKafkaProducerService {

    private final KafkaProperties kafkaProperties;

    private final RetryTemplate kafkaRetryTemplate;

    private final KafkaTemplate<String, OrderCardDto> kafkaTemplate;

    private final KafkaProducerDecorator kafkaProducerDecorator;

    @Override
    public void sendNoWait(OrderCardDto request) {
        request.validate();
        ProducerRecord<String, OrderCardDto> record = getRecord(kafkaProperties.getOrderRequestsTopic(), request);
        loggingMessage(request);
        kafkaProducerDecorator.send(kafkaTemplate, record);
    }

    @Override
    public void sendWithWait(OrderCardDto request) {
        request.validate();
        kafkaRetryTemplate.execute(context -> {
            try {
                ProducerRecord<String, OrderCardDto> record =
                        getRecord(kafkaProperties.getOrderRequestsTopic(), request);

                loggingMessage(request);
                kafkaProducerDecorator.send(kafkaTemplate, record)
                        .get(kafkaProperties.getTimeoutSeconds(), TimeUnit.SECONDS);

                return null;

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Failed to send request to Kafka", e);
                throw new IllegalStateException("Interrupted while waiting for Kafka send", e);
            } catch (ExecutionException | TimeoutException e) {
                log.error("Failed to send request to Kafka", e);
                throw new IllegalStateException("Failed to send message to Kafka", e);
            }
        });
    }

    private ProducerRecord<String, OrderCardDto> getRecord(String topic, OrderCardDto message) {
        return new ProducerRecord<>(topic, message.getTraceId(), message);
    }

    private static void loggingMessage(OrderCardDto message) {
        log.debug("Order message: traceId={}, userId={}, cardId={}, cardType={}, orderType={}, comment={}, createdAt={}",
                message.getTraceId(), message.getUserId(), message.getCardId(), message.getCardType(), message.getOrderType(), message.getComment(), message.getCreatedAt());
    }
}
