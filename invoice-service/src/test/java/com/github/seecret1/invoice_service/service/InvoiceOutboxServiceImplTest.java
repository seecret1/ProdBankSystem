package com.github.seecret1.invoice_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.dto.transaction.TransactionDto;
import com.github.seecret1.invoice_service.entity.InvoiceOutbox;
import com.github.seecret1.invoice_service.entity.enums.PaymentStatus;
import com.github.seecret1.invoice_service.entity.enums.PaymentType;
import com.github.seecret1.invoice_service.entity.enums.TransactionStatus;
import com.github.seecret1.invoice_service.entity.enums.TransactionType;
import com.github.seecret1.invoice_service.repository.InvoiceOutboxJdbcRepository;
import com.github.seecret1.invoice_service.service.impl.InvoiceOutboxServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceOutboxServiceImplTest {

    @Mock private InvoiceOutboxJdbcRepository repository;
    @Mock private ObjectMapper objectMapper;
    @InjectMocks private InvoiceOutboxServiceImpl service;

    @Test
    void savesInvoiceResponsesAsOneJdbcBatch() throws Exception {
        TransactionMessage first = message("tx-1", "payment-1", PaymentStatus.COMPLETED);
        TransactionMessage second = message("tx-2", "payment-2", PaymentStatus.FAILED);
        when(objectMapper.convertValue(first.getData(), TransactionDto.class))
                .thenReturn((TransactionDto) first.getData());
        when(objectMapper.convertValue(second.getData(), TransactionDto.class))
                .thenReturn((TransactionDto) second.getData());
        when(objectMapper.writeValueAsString(first)).thenReturn("{\"traceId\":\"tx-1\"}");
        when(objectMapper.writeValueAsString(second)).thenReturn("{\"traceId\":\"tx-2\"}");

        service.saveBatch(List.of(first, second));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<InvoiceOutbox>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).saveBatch(captor.capture());
        assertThat(captor.getValue()).hasSize(2);
        assertThat(captor.getValue()).extracting(InvoiceOutbox::getPaymentId)
                .containsExactly("payment-1", "payment-2");
        assertThat(captor.getValue()).extracting(InvoiceOutbox::getStatus)
                .containsExactly(PaymentStatus.COMPLETED, PaymentStatus.FAILED);
        assertThat(captor.getValue()).allSatisfy(outbox -> {
            assertThat(outbox.getRetryCount()).isZero();
            assertThat(outbox.getCreatedAt()).isNotNull();
            assertThat(outbox.getProcessedAt()).isNull();
        });
    }

    private static TransactionMessage message(String transactionId, String paymentId, PaymentStatus status) {
        TransactionDto dto = new TransactionDto(
                "user-1", paymentId, "source-1", "destination-1",
                new BigDecimal("75.00"), "RUB", TransactionType.CREDIT, TransactionStatus.PROCESSING
        );
        return TransactionMessage.builder()
                .traceId(transactionId).userId("user-1")
                .sourceInvoiceId("source-1").destinationInvoiceId("destination-1")
                .amount(new BigDecimal("75.00")).currency("RUB")
                .paymentType(PaymentType.TRANSFER).status(status).data(dto)
                .build();
    }
}
