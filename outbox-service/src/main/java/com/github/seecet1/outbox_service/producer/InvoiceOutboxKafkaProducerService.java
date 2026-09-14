package com.github.seecet1.outbox_service.producer;

import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.entity.InvoiceOutbox;

import java.util.List;

public interface InvoiceOutboxKafkaProducerService {

    List<KafkaSendResult> sendBatch(List<InvoiceOutbox> events);
}
