package com.github.seecet1.outbox_service.producer;

import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.entity.BaseOutboxEntity;

import java.util.List;

public interface OutboxKafkaProducer<T extends BaseOutboxEntity> {

    List<KafkaSendResult> sendBatch(List<T> events);
}
