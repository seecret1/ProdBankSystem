package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.entity.PaymentOutbox;
import com.github.seecet1.outbox_service.producer.PaymentMessageKafkaProducerService;
import com.github.seecet1.outbox_service.repository.PaymentOutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service("paymentOutboxService")
public class PaymentOutboxServiceImpl extends AbstractOutboxService<PaymentOutbox> {

    public PaymentOutboxServiceImpl(
            PaymentOutboxRepository repository,
            PaymentMessageKafkaProducerService producer,
            @Value("${app.scheduler.payment-service.limit}") int limit,
            @Value("${app.scheduler.payment-service.lease-duration}") Duration leaseDuration
    ) {
        super(repository, producer, limit, leaseDuration);
    }
}
