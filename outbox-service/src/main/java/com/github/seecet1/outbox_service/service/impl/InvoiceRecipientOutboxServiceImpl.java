package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.entity.RecipientOutbox;
import com.github.seecet1.outbox_service.producer.RecipientOutboxKafkaProducerService;
import com.github.seecet1.outbox_service.repository.InvoiceRecipientOutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service("invoiceRecipientOutboxService")
public class InvoiceRecipientOutboxServiceImpl extends AbstractOutboxService<RecipientOutbox> {

    public InvoiceRecipientOutboxServiceImpl(
            InvoiceRecipientOutboxRepository repository,
            RecipientOutboxKafkaProducerService producer,
            @Value("${app.scheduler.recipient-invoice.limit}") int limit,
            @Value("${app.scheduler.recipient-invoice.lease-duration}") Duration leaseDuration
    ) {
        super(repository, producer, limit, leaseDuration);
    }
}
