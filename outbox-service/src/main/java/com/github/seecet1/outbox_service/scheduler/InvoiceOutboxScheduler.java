package com.github.seecet1.outbox_service.scheduler;

import com.github.seecet1.outbox_service.entity.InvoiceOutbox;
import com.github.seecet1.outbox_service.service.OutboxService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InvoiceOutboxScheduler {

    private final OutboxService<InvoiceOutbox> outboxService;

    public InvoiceOutboxScheduler(
            @Qualifier("invoiceOutboxService") OutboxService<InvoiceOutbox> outboxService
    ) {
        this.outboxService = outboxService;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.invoice-service.fixed-delay}")
    public void publish() {
        outboxService.getAndSendInKafka();
    }
}
