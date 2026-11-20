package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.entity.TransactionOutbox;
import com.github.seecet1.outbox_service.producer.TransactionOutboxKafkaProducerService;
import com.github.seecet1.outbox_service.repository.TransactionOutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service("transactionOutboxService")
public class TransactionOutboxServiceImpl extends AbstractOutboxService<TransactionOutbox> {

    public TransactionOutboxServiceImpl(
            TransactionOutboxRepository repository,
            TransactionOutboxKafkaProducerService producer,
            @Value("${app.scheduler.transaction-service.limit}") int limit,
            @Value("${app.scheduler.transaction-service.lease-duration}") Duration leaseDuration
    ) {
        super(repository, producer, limit, leaseDuration);
    }
}
