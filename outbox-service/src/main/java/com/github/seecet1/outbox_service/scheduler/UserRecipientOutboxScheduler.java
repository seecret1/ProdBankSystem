package com.github.seecet1.outbox_service.scheduler;

import com.github.seecet1.outbox_service.entity.RecipientOutbox;
import com.github.seecet1.outbox_service.service.OutboxService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class UserRecipientOutboxScheduler {

    private final OutboxService<RecipientOutbox> outboxService;

    public UserRecipientOutboxScheduler(
            @Qualifier("userRecipientOutboxService") OutboxService<RecipientOutbox> outboxService
    ) {
        this.outboxService = outboxService;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.recipient-user.fixed-delay}")
    public void publish() {
        outboxService.getAndSendInKafka();
    }
}
