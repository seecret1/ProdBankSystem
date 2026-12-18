package com.github.seecret1.payment_service.kafka.consumer;

import com.github.seecret1.kafka_common.metrics.KafkaConsumerDecorator;
import com.github.seecret1.payment_service.dto.message.TransactionMessage;
import com.github.seecret1.payment_service.service.processing.PaymentProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResponsePaymentConsumer {

    private final PaymentProcessingService paymentProcessingService;

    private final KafkaConsumerDecorator kafkaConsumerDecorator;

    @KafkaListener(
            topics = "${app.kafka.topic}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void listenBaseMessageInResponseTopic(
            List<ConsumerRecord<String, TransactionMessage>> records
    ) {
        List<TransactionMessage> messages = records.stream()
                .map(ConsumerRecord::value)
                .toList();
        log.info("Payment response batch received: size={}", messages.size());

        try {
            kafkaConsumerDecorator.processBatch(
                    records,
                    batch -> paymentProcessingService.processMessages(messages)
            );
            paymentProcessingService.processMessages(messages);
            log.debug("Payment response batch processed successfully: size={}", messages.size());
        } catch (Exception ex) {
            log.error("Error while creating order. Send to retry topic", ex);
            throw ex;
        }
    }
}
