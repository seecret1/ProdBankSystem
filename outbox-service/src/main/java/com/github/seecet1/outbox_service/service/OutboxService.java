package com.github.seecet1.outbox_service.service;

import com.github.seecet1.outbox_service.entity.BaseOutboxEntity;

public interface OutboxService<T extends BaseOutboxEntity> {

    void getAndSendInKafka();
}
