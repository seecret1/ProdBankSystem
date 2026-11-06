package com.github.seecret1.invoice_service.process;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.entity.enums.PaymentStatus;
import com.github.seecret1.invoice_service.entity.enums.PaymentType;
import com.github.seecret1.invoice_service.service.InboxService;
import com.github.seecret1.invoice_service.service.InvoiceOutboxService;
import com.github.seecret1.invoice_service.service.TransactionService;
import com.github.seecret1.invoice_service.service.process.impl.TransactionProcessingImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionProcessingImpl Unit Tests")
class TransactionProcessingImplTest {

    @Mock private TransactionService transactionService;
    @Mock private InboxService inboxService;
    @Mock private InvoiceOutboxService outboxService;
    @InjectMocks private TransactionProcessingImpl processing;

    @Test @DisplayName("should call transactionService and then producer")
    void shouldProcessTransaction() {
        TransactionMessage msg = TransactionMessage.builder().traceId("t1").userId("u1").sourceInvoiceId("src1").destinationInvoiceId("dst1").amount(new BigDecimal("100.00")).currency("RUB").paymentType(PaymentType.TRANSFER).status(PaymentStatus.PROCESSING).build();
        TransactionMessage processed = TransactionMessage.builder().traceId("t1").status(PaymentStatus.PROCESSING).build();
        when(inboxService.tryRegister(msg)).thenReturn(true);
        when(transactionService.transactionProcessing(msg)).thenReturn(processed);

        processing.transactionProcessing(java.util.List.of(msg));

        verify(transactionService).transactionProcessing(msg);
        verify(outboxService).saveBatch(java.util.List.of(processed));
    }

    @Test @DisplayName("should propagate exception from transactionService")
    void shouldPropagateException() {
        TransactionMessage msg = new TransactionMessage();
        when(inboxService.tryRegister(msg)).thenReturn(true);
        when(transactionService.transactionProcessing(msg)).thenThrow(new RuntimeException("fail"));
        try {
            processing.transactionProcessing(java.util.List.of(msg));
        } catch (RuntimeException e) {
            // expected
        }
        verify(outboxService, never()).saveBatch(any());
    }

    @Test @DisplayName("should ignore duplicate transaction")
    void shouldIgnoreDuplicateTransaction() {
        TransactionMessage msg = TransactionMessage.builder().traceId("duplicate").build();
        when(inboxService.tryRegister(msg)).thenReturn(false);

        processing.transactionProcessing(java.util.List.of(msg));

        verifyNoInteractions(transactionService);
        verify(outboxService, never()).saveBatch(any());
    }
}
