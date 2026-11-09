package com.github.seecret1.invoice_service.service.process.impl.error;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.entity.enums.PaymentStatus;
import com.github.seecret1.invoice_service.service.InboxService;
import com.github.seecret1.invoice_service.service.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;


@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionErrorProcessing {

    private final InboxService inboxService;

    private final OutboxService outboxService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void process(TransactionMessage message) {
        if (!inboxService.tryRegister(message)) {
            log.info("Terminal transaction message already processed: traceId={}", message.getTraceId());
            return;
        }

        message.setStatus(PaymentStatus.FAILED);
        outboxService.save(message);

        log.error("Transaction processing exhausted retries: traceId={}",
                message.getTraceId());
    }
}
