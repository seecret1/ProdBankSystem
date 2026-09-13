package com.github.seecet1.outbox_service.producer;

import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.entity.TransactionOutbox;

import java.util.List;

public interface TransactionOutboxKafkaProducerService {

    List<KafkaSendResult> sendBatch(List<TransactionOutbox> events);
}
