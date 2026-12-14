package com.github.seecret1.cardservice.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CardOutboxScheduler {

    private final CardOutboxService cardOutboxService;

    @Scheduled(fixedDelayString = "${app.outbox.fixed-delay:1000}")
    void publish() {
        cardOutboxService.publishPending();
    }
}
