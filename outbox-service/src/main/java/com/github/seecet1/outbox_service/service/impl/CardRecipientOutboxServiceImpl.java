package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.entity.RecipientOutbox;
import com.github.seecet1.outbox_service.producer.RecipientOutboxKafkaProducerService;
import com.github.seecet1.outbox_service.repository.CardRecipientOutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service("cardRecipientOutboxService")
public class CardRecipientOutboxServiceImpl extends AbstractOutboxService<RecipientOutbox> {

    public CardRecipientOutboxServiceImpl(
            CardRecipientOutboxRepository repository,
            RecipientOutboxKafkaProducerService producer,
            @Value("${app.scheduler.recipient-card.limit}") int limit,
            @Value("${app.scheduler.recipient-card.lease-duration}") Duration leaseDuration
    ) {
        super(repository, producer, limit, leaseDuration);
    }
}
