package com.github.seecet1.outbox_service.producer;

import com.github.seecet1.outbox_service.entity.PaymentOutbox;

public interface PaymentMessageKafkaProducerService extends OutboxKafkaProducer<PaymentOutbox> {
}
