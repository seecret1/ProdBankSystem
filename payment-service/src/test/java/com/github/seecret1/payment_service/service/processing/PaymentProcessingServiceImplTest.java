package com.github.seecret1.payment_service.service.processing;

import com.github.seecret1.payment_service.dto.message.TransactionMessage;
import com.github.seecret1.payment_service.entity.enums.PaymentStatus;
import com.github.seecret1.payment_service.entity.enums.PaymentType;
import com.github.seecret1.payment_service.service.PaymentNotificationService;
import com.github.seecret1.payment_service.service.PaymentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentProcessingServiceImpl Unit Tests")
class PaymentProcessingServiceImplTest {

    @Mock
    private PaymentService paymentService;

    @Mock
    private PaymentNotificationService paymentNotificationService;

    @InjectMocks
    private PaymentProcessingServiceImpl processingService;

    @Test
    @DisplayName("processMessages: should delegate the complete batch to JDBC update")
    void shouldDelegateBatch() {
        var message = TransactionMessage.builder()
                .traceId(UUID.randomUUID().toString())
                .userId("user-1")
                .sourceInvoiceId("src-1")
                .destinationInvoiceId("dst-1")
                .amount(new BigDecimal("100.00"))
                .currency("RUB")
                .paymentType(PaymentType.TRANSFER)
                .status(PaymentStatus.COMPLETED)
                .build();

        processingService.processMessages(List.of(message));

        var ordered = inOrder(paymentService, paymentNotificationService);
        ordered.verify(paymentService).updateBatch(List.of(message));
        ordered.verify(paymentNotificationService).sendStatusNotification(message);
    }

    @Test
    @DisplayName("processMessages: should pass an empty poll as an empty batch")
    void shouldDelegateEmptyBatch() {
        processingService.processMessages(List.of());

        verify(paymentService).updateBatch(List.of());
        verifyNoInteractions(paymentNotificationService);
    }
}
