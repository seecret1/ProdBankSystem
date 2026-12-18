package com.github.seecret1.payment_service.kafka.consumer;

import com.github.seecret1.kafka_common.metrics.KafkaConsumerDecorator;
import com.github.seecret1.payment_service.dto.recipient.RecipientCardEvent;
import com.github.seecret1.payment_service.dto.recipient.RecipientInvoiceEvent;
import com.github.seecret1.payment_service.dto.recipient.RecipientUserEvent;
import com.github.seecret1.payment_service.service.RecipientDirectoryService;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RecipientDirectoryConsumer {

    private final RecipientDirectoryService recipientDirectoryService;

    private final KafkaConsumerDecorator kafkaConsumerDecorator;

    @KafkaListener(
            topics = "${app.kafka.recipient-users-topic}",
            groupId = "${app.kafka.recipient-directory-group-id}",
            containerFactory = "recipientUserKafkaListenerContainerFactory"
    )
    public void consumeUser(ConsumerRecord<String, RecipientUserEvent> event) {
        kafkaConsumerDecorator.process(event, recipientDirectoryService::apply);
    }

    @KafkaListener(
            topics = "${app.kafka.recipient-invoices-topic}",
            groupId = "${app.kafka.recipient-directory-group-id}",
            containerFactory = "recipientInvoiceKafkaListenerContainerFactory"
    )
    public void consumeInvoice(ConsumerRecord<String, RecipientInvoiceEvent> event) {
        kafkaConsumerDecorator.process(event, recipientDirectoryService::apply);
    }

    @KafkaListener(
            topics = "${app.kafka.recipient-cards-topic}",
            groupId = "${app.kafka.recipient-directory-group-id}",
            containerFactory = "recipientCardKafkaListenerContainerFactory"
    )
    public void consumeCard(ConsumerRecord<String, RecipientCardEvent> event) {
        kafkaConsumerDecorator.process(event, recipientDirectoryService::apply);
    }
}
