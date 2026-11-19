package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.entity.InvoiceOutbox;
import com.github.seecet1.outbox_service.producer.InvoiceOutboxKafkaProducerService;
import com.github.seecet1.outbox_service.repository.InvoiceOutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service("invoiceOutboxService")
public class InvoiceOutboxServiceImpl extends AbstractOutboxService<InvoiceOutbox> {

    public InvoiceOutboxServiceImpl(
            InvoiceOutboxRepository repository,
            InvoiceOutboxKafkaProducerService producer,
            @Value("${app.scheduler.invoice-service.limit}") int limit,
            @Value("${app.scheduler.invoice-service.lease-duration}") Duration leaseDuration
    ) {
        super(repository, producer, limit, leaseDuration);
    }
}
