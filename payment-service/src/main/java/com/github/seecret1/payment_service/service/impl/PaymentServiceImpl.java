package com.github.seecret1.payment_service.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.payment_service.aop.PaymentSecurityContext;
import com.github.seecret1.payment_service.dto.message.TransactionMessage;
import com.github.seecret1.payment_service.dto.payment.PaymentRequest;
import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.dto.payment.PaymentStatusUpdate;
import com.github.seecret1.payment_service.dto.transaction.TransactionDto;
import com.github.seecret1.payment_service.entity.Payment;
import com.github.seecret1.payment_service.entity.enums.PaymentStatus;
import com.github.seecret1.payment_service.exception.PaymentSecurityException;
import com.github.seecret1.payment_service.mapper.PaymentManualMapper;
import com.github.seecret1.payment_service.repository.PaymentRepository;
import com.github.seecret1.payment_service.repository.PaymentJdbcRepository;
import com.github.seecret1.payment_service.service.OutboxService;
import com.github.seecret1.payment_service.service.PaymentService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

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

    private final PaymentSecurityContext paymentSecurityContext;

    @Override
    public PaymentResponse create(String userId, PaymentRequest request) {
        log.info("Creating payment for user: {}", userId);

        boolean confirmationRequired = paymentSecurityContext.isTransferConfirmationRequired();
        PaymentStatus initialStatus = confirmationRequired
                ? PaymentStatus.AWAITING_CONFIRMATION
                : PaymentStatus.CREATED;
        Payment orderPayment = paymentMapper.toPayment(userId, request, initialStatus);
        String confirmationToken = null;

        if (confirmationRequired) {
            confirmationToken = UUID.randomUUID() + "." + UUID.randomUUID();
            orderPayment.setConfirmationTokenHash(hashToken(confirmationToken));
            orderPayment.setConfirmationExpiresAt(Instant.now().plus(Duration.ofMinutes(5)));
        }
        paymentRepository.save(orderPayment);

        var dto = confirmationRequired
                ? paymentMapper.toPaymentResponse(orderPayment, confirmationToken)
                : paymentMapper.toPaymentResponse(orderPayment);

        if (!confirmationRequired) {
            outboxService.saveOutbox(orderPayment, dto);
        }
        log.debug("Created order: {}", orderPayment);
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "paymentById", key = "{#userId, #paymentId}")
    public PaymentResponse getById(String userId, String paymentId) {
        return paymentRepository.findByIdAndUserId(paymentId, userId)
                .map(paymentMapper::toPaymentResponse)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Payment not found: " + paymentId
                ));
    }

    @Override
    @CachePut(value = "paymentById", key = "{#userId, #paymentId}")
    public PaymentResponse confirm(String userId, String paymentId, String confirmationToken) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Payment not found: " + paymentId
                ));

        if (!payment.getUserId().equals(userId)) {
            throw new PaymentSecurityException("Payment does not belong to the current user");
        }
        if (payment.getStatus() != PaymentStatus.AWAITING_CONFIRMATION
                || payment.getConfirmationExpiresAt() == null
                || !payment.getConfirmationExpiresAt().isAfter(Instant.now())
                || !constantTimeEquals(payment.getConfirmationTokenHash(), hashToken(confirmationToken))) {
            throw new PaymentSecurityException("Payment confirmation is invalid or expired");
        }
        payment.setStatus(PaymentStatus.CREATED);
        payment.setConfirmationTokenHash(null);
        payment.setConfirmationExpiresAt(null);
        paymentRepository.save(payment);
        PaymentResponse response = paymentMapper.toPaymentResponse(payment);
        outboxService.saveOutbox(payment, response);
        return response;
    }

    @Override
    @CacheEvict(value = "paymentById", allEntries = true)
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
    @CacheEvict(value = "paymentById", allEntries = true)
    public void updateBatch(List<TransactionMessage> messages) {
        Map<String, PaymentStatus> statusesByPaymentId = new LinkedHashMap<>();
        for (TransactionMessage message : messages) {
            TransactionDto transaction = objectMapper.convertValue(message.getData(), TransactionDto.class);
            statusesByPaymentId.put(transaction.paymentId(), message.getStatus());
        }

        List<PaymentStatusUpdate> updates = statusesByPaymentId.entrySet().stream()
                .map(entry -> new PaymentStatusUpdate(entry.getKey(), entry.getValue()))
                .toList();
        paymentJdbcRepository.updateStatuses(updates);
    }

    private static String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot hash payment confirmation token", ex);
        }
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || actual == null) return false;
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }
}
