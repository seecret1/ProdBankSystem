package com.github.seecret1.payment_service.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.payment_service.dto.message.TransactionMessage;
import com.github.seecret1.payment_service.dto.payment.PaymentRequest;
import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.dto.transaction.TransactionDto;
import com.github.seecret1.payment_service.entity.Payment;
import com.github.seecret1.payment_service.entity.enums.PaymentStatus;
import com.github.seecret1.payment_service.mapper.PaymentManualMapper;
import com.github.seecret1.payment_service.repository.PaymentRepository;
import com.github.seecret1.payment_service.repository.PaymentJdbcRepository;
import com.github.seecret1.payment_service.service.OutboxService;
import com.github.seecret1.payment_service.service.PaymentService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;

    private final PaymentJdbcRepository paymentJdbcRepository;

    private final OutboxService outboxService;

    private final PaymentManualMapper paymentMapper;

    private final ObjectMapper objectMapper;

    @Override
    public PaymentResponse create(String userId, PaymentRequest request) {
        log.info("Creating payment for user: {}", userId);

        Payment orderPayment = paymentMapper.toPayment(userId, request, PaymentStatus.CREATED);
        paymentRepository.save(orderPayment);
        var dto = paymentMapper.toPaymentResponse(orderPayment);
        outboxService.saveOutbox(orderPayment, dto);
        log.debug("Created order: {}", orderPayment);
        return dto;
    }

    @Override
    public PaymentResponse update(TransactionMessage message) {
        log.info("Update payment the user: {}", message.getUserId());

        TransactionDto transaction = objectMapper.convertValue(message.getData(), TransactionDto.class);
        var payment = paymentRepository.findById(transaction.paymentId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Not found payment by ID: " + transaction.paymentId()
                ));
        payment.setStatus(message.getStatus());
        paymentRepository.save(payment);
        log.debug("Payment body: {}", payment);
        return paymentMapper.toPaymentResponse(payment);
    }

    @Override
    public void updateBatch(List<TransactionMessage> messages) {
        Map<String, PaymentStatus> statusesByPaymentId = new LinkedHashMap<>();
        for (TransactionMessage message : messages) {
            TransactionDto transaction = objectMapper.convertValue(message.getData(), TransactionDto.class);
            statusesByPaymentId.put(transaction.paymentId(), message.getStatus());
        }

        List<PaymentJdbcRepository.PaymentStatusUpdate> updates = statusesByPaymentId.entrySet().stream()
                .map(entry -> new PaymentJdbcRepository.PaymentStatusUpdate(entry.getKey(), entry.getValue()))
                .toList();
        paymentJdbcRepository.updateStatuses(updates);
    }
}
