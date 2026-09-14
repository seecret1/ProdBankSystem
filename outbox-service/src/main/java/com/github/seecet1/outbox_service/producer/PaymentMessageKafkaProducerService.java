package com.github.seecet1.outbox_service.producer;

import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.entity.PaymentOutbox;

import java.util.List;

public interface PaymentMessageKafkaProducerService {

    List<KafkaSendResult> sendBatch(List<PaymentOutbox> events);
}
