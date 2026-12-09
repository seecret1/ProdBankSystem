package com.github.seecret1.userservice.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RecipientOutboxScheduler {

    private final PersonOutboxService personOutboxService;

    @Scheduled(fixedDelayString = "${app.outbox.fixed-delay:1000}")
    void publish() {
        personOutboxService.publishPending();
    }
}
