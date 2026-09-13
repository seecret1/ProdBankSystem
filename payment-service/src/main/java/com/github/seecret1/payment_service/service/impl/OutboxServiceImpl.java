package com.github.seecret1.payment_service.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.entity.PaymentOutbox;
import com.github.seecret1.payment_service.entity.Payment;
import com.github.seecret1.payment_service.repository.OutboxRepository;
import com.github.seecret1.payment_service.service.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED, propagation = Propagation.MANDATORY)
public class OutboxServiceImpl implements OutboxService {

    private final OutboxRepository outboxRepository;

    private final ObjectMapper objectMapper;

    //TODO: возможно следует заменить на JDBC
    @Override
    public void saveOutbox(
            Payment payment,
            PaymentResponse paymentResponse
    ) {
        try {
            PaymentOutbox paymentOutbox = PaymentOutbox.builder()
                    .userId(payment.getUserId())
                    .paymentId(payment.getId())
                    .sourceInvoiceId(payment.getSourceInvoiceId())
                    .destinationInvoiceId(payment.getDestinationInvoiceId())
                    .amount(payment.getAmount())
                    .currency(payment.getCurrency())
                    .status(payment.getStatus())
                    .eventType(payment.getPaymentType())
                    .payload(objectMapper.writeValueAsString(paymentResponse))
                    .retryCount(0)
                    .build();
            outboxRepository.save(paymentOutbox);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize payment outbox payload", e);
        }
    }
}
