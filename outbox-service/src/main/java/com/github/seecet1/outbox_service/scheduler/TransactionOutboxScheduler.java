package com.github.seecet1.outbox_service.scheduler;

import com.github.seecet1.outbox_service.entity.TransactionOutbox;
import com.github.seecet1.outbox_service.service.OutboxService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TransactionOutboxScheduler {

    private final OutboxService<TransactionOutbox> outboxService;

    public TransactionOutboxScheduler(
            @Qualifier("transactionOutboxService") OutboxService<TransactionOutbox> outboxService
    ) {
        this.outboxService = outboxService;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.transaction-service.fixed-delay}")
    public void publish() {
        outboxService.getAndSendInKafka();
    }
}
