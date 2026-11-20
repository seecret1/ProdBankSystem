package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.entity.RecipientOutbox;
import com.github.seecet1.outbox_service.producer.RecipientOutboxKafkaProducerService;
import com.github.seecet1.outbox_service.repository.UserRecipientOutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service("userRecipientOutboxService")
public class UserRecipientOutboxServiceImpl extends AbstractOutboxService<RecipientOutbox> {

    public UserRecipientOutboxServiceImpl(
            UserRecipientOutboxRepository repository,
            RecipientOutboxKafkaProducerService producer,
            @Value("${app.scheduler.recipient-user.limit}") int limit,
            @Value("${app.scheduler.recipient-user.lease-duration}") Duration leaseDuration
    ) {
        super(repository, producer, limit, leaseDuration);
    }
}
