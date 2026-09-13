package com.github.seecet1.outbox_service.scheduler;

import com.github.seecet1.outbox_service.entity.PaymentOutbox;
import com.github.seecet1.outbox_service.service.OutboxService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PaymentOutboxScheduler {

    private final OutboxService<PaymentOutbox> outboxService;

    public PaymentOutboxScheduler(
            @Qualifier("paymentOutboxService") OutboxService<PaymentOutbox> outboxService
    ) {
        this.outboxService = outboxService;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.payment-service.fixed-delay}")
    public void worked() {
        outboxService.getAndSendInKafka();
    }
}
