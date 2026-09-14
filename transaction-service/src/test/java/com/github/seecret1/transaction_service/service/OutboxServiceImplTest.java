package com.github.seecret1.transaction_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.transaction_service.dto.transaction.TransactionDto;
import com.github.seecret1.transaction_service.entity.Transaction;
import com.github.seecret1.transaction_service.entity.TransactionOutbox;
import com.github.seecret1.transaction_service.entity.enums.OutboxMessageType;
import com.github.seecret1.transaction_service.entity.enums.PaymentStatus;
import com.github.seecret1.transaction_service.entity.enums.PaymentType;
import com.github.seecret1.transaction_service.entity.enums.TransactionStatus;
import com.github.seecret1.transaction_service.entity.enums.TransactionType;
import com.github.seecret1.transaction_service.repository.OutboxJdbcRepository;
import com.github.seecret1.transaction_service.service.impl.OutboxServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxServiceImplTest {

    @Mock private OutboxJdbcRepository repository;
    @Mock private ObjectMapper objectMapper;
    @InjectMocks private OutboxServiceImpl service;

    @Test
    void savesTransactionOutboxAsOneJdbcBatch() throws Exception {
        Transaction first = transaction("tx-1", "payment-1");
        Transaction second = transaction("tx-2", "payment-2");
        TransactionDto firstDto = dto("tx-1", "payment-1");
        TransactionDto secondDto = dto("tx-2", "payment-2");
        when(objectMapper.writeValueAsString(firstDto)).thenReturn("{\"id\":\"tx-1\"}");
        when(objectMapper.writeValueAsString(secondDto)).thenReturn("{\"id\":\"tx-2\"}");

        service.saveOutbox(
                List.of(first, second),
                List.of(firstDto, secondDto),
                OutboxMessageType.TRANSACTION_REQUEST
        );

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<TransactionOutbox>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).saveBatch(captor.capture());
        assertThat(captor.getValue()).hasSize(2)
                .allSatisfy(outbox -> {
                    assertThat(outbox.getMessageType()).isEqualTo(OutboxMessageType.TRANSACTION_REQUEST);
                    assertThat(outbox.getRetryCount()).isZero();
                    assertThat(outbox.getProcessedAt()).isNull();
                });
        assertThat(captor.getValue()).extracting(TransactionOutbox::getTransactionId)
                .containsExactly("tx-1", "tx-2");
    }

    private static Transaction transaction(String id, String paymentId) {
        return Transaction.builder()
                .id(id).paymentId(paymentId).userId("user-1")
                .sourceInvoiceId("source-1").destinationInvoiceId("destination-1")
                .amount(new BigDecimal("50.00")).currency("RUB")
                .paymentType(PaymentType.TRANSFER).paymentStatus(PaymentStatus.CREATED)
                .transactionType(TransactionType.CREDIT).status(TransactionStatus.PENDING)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();
    }

    private static TransactionDto dto(String id, String paymentId) {
        return new TransactionDto(
                id, "user-1", paymentId, "source-1", "destination-1",
                new BigDecimal("50.00"), "RUB", TransactionType.CREDIT, TransactionStatus.PENDING
        );
    }
}
