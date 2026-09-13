package com.github.seecet1.outbox_service.producer.impl;

import com.github.seecet1.outbox_service.config.kafka.properties.KafkaProperties;
import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.dto.message.TransactionMessage;
import com.github.seecet1.outbox_service.entity.PaymentOutbox;
import com.github.seecet1.outbox_service.mapper.ManualMapper;
import com.github.seecet1.outbox_service.producer.PaymentMessageKafkaProducerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentMessageKafkaProducerServiceImpl implements PaymentMessageKafkaProducerService {

    private final ManualMapper manualMapper;

    private final KafkaProperties kafkaProperties;

    private final KafkaTemplate<String, TransactionMessage> kafkaTemplate;

    @Override
    public List<KafkaSendResult> sendBatch(List<PaymentOutbox> events) {
        List<CompletableFuture<KafkaSendResult>> futures = new ArrayList<>(events.size());

        for (PaymentOutbox event : events) {
            try {
                TransactionMessage message = manualMapper.toTransactionMessage(event);

                ProducerRecord<String, TransactionMessage> record = createRecord(kafkaProperties.getTransactionTopic(), message);
                futures.add(kafkaTemplate.send(record)
                        .handle((result, exception) -> new KafkaSendResult(
                                event.getId(), exception == null, exception
                        )));
            } catch (RuntimeException exception) {
                futures.add(CompletableFuture.completedFuture(
                        new KafkaSendResult(event.getId(), false, exception)
                ));
            }
        }
        return futures.stream()
                .map(CompletableFuture::join)
                .toList();
    }

    private ProducerRecord<String, TransactionMessage> createRecord(
            String topic,
            TransactionMessage message
    ) {
        logging(message);
        return new ProducerRecord<>(topic, message.getTraceId(), message);
    }

    private static void logging(TransactionMessage message) {
        log.debug("Sending message: traceId={}, data={}, timestamp={}",
                message.getTraceId(), message.getData(), message.getTimestamp());
    }
}
