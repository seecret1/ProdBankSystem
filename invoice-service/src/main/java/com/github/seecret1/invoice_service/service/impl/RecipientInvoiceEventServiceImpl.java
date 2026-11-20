package com.github.seecret1.invoice_service.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.invoice_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.invoice_service.dto.recipient.RecipientInvoiceEvent;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.RecipientEventOutbox;
import com.github.seecret1.invoice_service.repository.RecipientEventOutboxRepository;
import com.github.seecret1.invoice_service.service.RecipientInvoiceEventService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Slf4j
public class RecipientInvoiceEventServiceImpl implements RecipientInvoiceEventService {
    private final RecipientEventOutboxRepository repository;
    private final ObjectMapper objectMapper;
    private final KafkaProperties kafkaProperties;

    public RecipientInvoiceEventServiceImpl(
            RecipientEventOutboxRepository repository,
            ObjectMapper objectMapper,
            KafkaProperties kafkaProperties
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.kafkaProperties = kafkaProperties;
    }

    @Override
    @Transactional
    public void enqueue(Invoice invoice, boolean active) {
        long version = repository.nextEventVersion();
        String eventId = UUID.randomUUID().toString();
        String aggregateKey = invoice.getUserId() + ":" + invoice.getCurrency();
        var event = new RecipientInvoiceEvent(
                eventId,
                invoice.getUserId(),
                invoice.getCurrency(),
                active ? invoice.getId() : null,
                active,
                version,
                Instant.now()
        );
        log.debug("Enqueuing recipient invoice event: eventId={}, userId={}, invoiceId={}, currency={}, active={}, version={}",
                eventId, invoice.getUserId(), invoice.getId(), invoice.getCurrency(), active, version);
        try {
            repository.save(RecipientEventOutbox.builder()
                    .id(eventId).aggregateKey(aggregateKey).eventVersion(version)
                    .topic(kafkaProperties.getRecipientInvoicesTopic())
                    .payload(objectMapper.writeValueAsString(event)).createdAt(event.occurredAt())
                    .retryCount(0).build());
            log.debug("Recipient invoice event enqueued: eventId={}, aggregateKey={}",
                    eventId, aggregateKey);
        } catch (Exception exception) {
            log.error("Could not enqueue recipient invoice event: eventId={}, aggregateKey={}",
                    eventId, aggregateKey, exception);
            throw new IllegalStateException("Could not create recipient invoice event", exception);
        }
    }

}
