package com.github.seecret1.payment_service.service.impl;

import com.github.seecret1.payment_service.aop.PaymentSecurityContext;
import com.github.seecret1.payment_service.dto.payment.PaymentRequest;
import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.dto.transfer.CardTransferRequest;
import com.github.seecret1.payment_service.dto.transfer.InvoiceTransferRequest;
import com.github.seecret1.payment_service.dto.transfer.PhoneTransferRequest;
import com.github.seecret1.payment_service.entity.enums.PaymentType;
import com.github.seecret1.payment_service.service.PaymentSecuritySettingsService;
import com.github.seecret1.payment_service.service.PaymentService;
import com.github.seecret1.payment_service.service.TransferService;
import com.github.seecret1.payment_service.service.RecipientDirectoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@Slf4j
@RequiredArgsConstructor
public class TransferServiceImpl implements TransferService {

    private final PaymentSecuritySettingsService securitySettingsService;

    private final PaymentSecurityContext securityContext;

    private final PaymentService paymentService;

    private final RecipientDirectoryService recipientDirectoryService;

    @Override
    public PaymentResponse createByInvoice(String userId, InvoiceTransferRequest request) {
        log.info("Creating invoice transfer: userId={}, sourceInvoiceId={}, amount={}, currency={}",
                userId, request.sourceInvoiceId(), request.amount(), request.currency());
        return createTransfer(
                userId,
                request.sourceInvoiceId(),
                request.destinationInvoiceId(),
                request.amount(),
                request.currency()
        );
    }

    @Override
    public PaymentResponse createByCard(String userId, CardTransferRequest request) {
        log.info("Creating card transfer: userId={}, sourceInvoiceId={}, amount={}, currency={}",
                userId, request.sourceInvoiceId(), request.amount(), request.currency());
        String destinationInvoiceId = recipientDirectoryService.resolveInvoiceIdByCard(
                request.destinationCardNumber()
        );
        log.debug("Card recipient resolved: destinationInvoiceId={}", destinationInvoiceId);
        return createTransfer(
                userId,
                request.sourceInvoiceId(),
                destinationInvoiceId,
                request.amount(),
                request.currency()
        );
    }

    @Override
    public PaymentResponse createByPhone(String userId, PhoneTransferRequest request) {
        log.info("Creating phone transfer: userId={}, sourceInvoiceId={}, amount={}, currency={}",
                userId, request.sourceInvoiceId(), request.amount(), request.currency());
        String destinationInvoiceId = recipientDirectoryService.resolveInvoiceId(
                request.destinationPhone(), request.currency());
        log.debug("Phone recipient resolved: destinationInvoiceId={}", destinationInvoiceId);
        return createTransfer(
                userId,
                request.sourceInvoiceId(),
                destinationInvoiceId,
                request.amount(),
                request.currency()
        );
    }

    private PaymentResponse createTransfer(
            String userId,
            String sourceInvoiceId,
            String destinationInvoiceId,
            BigDecimal amount,
            String currency
    ) {
        if (sourceInvoiceId.equals(destinationInvoiceId)) {
            throw new IllegalArgumentException("Source and destination invoices must be different");
        }

        var paymentRequest = new PaymentRequest(
                sourceInvoiceId,
                destinationInvoiceId,
                amount,
                PaymentType.TRANSFER,
                currency,
                null
        );
        boolean confirmationRequired = securitySettingsService.requiresConfirmation(userId, amount);
        try {
            PaymentResponse response = (PaymentResponse) securityContext.proceed(
                    confirmationRequired,
                    () -> paymentService.create(userId, paymentRequest)
            );
            log.info("Transfer payment created: paymentId={}, userId={}, confirmationRequired={}",
                    response.id(), userId, response.confirmationRequired());
            return response;
        } catch (RuntimeException | Error ex) {
            log.warn("Transfer creation failed: userId={}, sourceInvoiceId={}, destinationInvoiceId={}",
                    userId, sourceInvoiceId, destinationInvoiceId, ex);
            throw ex;
        } catch (Throwable ex) {
            log.error("Unexpected transfer creation failure: userId={}, sourceInvoiceId={}, destinationInvoiceId={}",
                    userId, sourceInvoiceId, destinationInvoiceId, ex);
            throw new IllegalStateException("Failed to create transfer", ex);
        }
    }
}
