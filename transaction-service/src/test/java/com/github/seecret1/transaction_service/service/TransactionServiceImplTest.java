package com.github.seecret1.transaction_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.transaction_service.dto.message.TransactionMessage;
import com.github.seecret1.transaction_service.dto.payment.PaymentResponse;
import com.github.seecret1.transaction_service.dto.transaction.TransactionDto;
import com.github.seecret1.transaction_service.entity.Transaction;
import com.github.seecret1.transaction_service.entity.enums.OutboxMessageType;
import com.github.seecret1.transaction_service.entity.enums.PaymentStatus;
import com.github.seecret1.transaction_service.entity.enums.PaymentType;
import com.github.seecret1.transaction_service.entity.enums.TransactionStatus;
import com.github.seecret1.transaction_service.entity.enums.TransactionType;
import com.github.seecret1.transaction_service.mapper.TransactionMapper;
import com.github.seecret1.transaction_service.repository.TransactionJdbcRepository;
import com.github.seecret1.transaction_service.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock private OutboxService outboxService;
    @Mock private TransactionJdbcRepository transactionJdbcRepository;
    @Mock private TransactionMapper transactionMapper;
    @Mock private ObjectMapper objectMapper;
    @InjectMocks private TransactionServiceImpl service;

    private Transaction transaction;
    private TransactionDto dto;

    @BeforeEach
    void setUp() {
        transaction = Transaction.builder()
                .id("tx-1").paymentId("payment-1").userId("user-1")
                .sourceInvoiceId("source-1").destinationInvoiceId("destination-1")
                .amount(new BigDecimal("100.00")).currency("RUB")
                .paymentType(PaymentType.TRANSFER).paymentStatus(PaymentStatus.CREATED)
                .transactionType(TransactionType.CREDIT).status(TransactionStatus.PENDING)
                .build();
        dto = new TransactionDto(
                "tx-1", "user-1", "payment-1", "source-1", "destination-1",
                new BigDecimal("100.00"), "RUB", TransactionType.CREDIT, TransactionStatus.PENDING
        );
    }

    @Test
    void processRequestPersistsTransactionAndOutboxAsBatches() {
        PaymentResponse payment = new PaymentResponse(
                "payment-1", "source-1", "destination-1",
                new BigDecimal("100.00"), PaymentType.TRANSFER, "RUB"
        );
        TransactionMessage message = TransactionMessage.builder()
                .paymentType(PaymentType.TRANSFER).status(PaymentStatus.CREATED).data(payment).build();
        when(objectMapper.convertValue(payment, PaymentResponse.class)).thenReturn(payment);
        when(transactionMapper.toEntity(message, payment.id())).thenReturn(transaction);
        when(transactionMapper.toDto(transaction)).thenReturn(dto);

        service.processRequest(List.of(message));

        verify(transactionJdbcRepository).saveBatch(List.of(transaction));
        verify(outboxService).saveOutbox(
                List.of(transaction), List.of(dto), OutboxMessageType.TRANSACTION_REQUEST
        );
    }

    @Test
    void processResponseUpdatesTransactionsAndCreatesResponseOutboxAsBatches() {
        TransactionMessage message = TransactionMessage.builder()
                .paymentType(PaymentType.TRANSFER).status(PaymentStatus.COMPLETED).data(dto).build();
        Transaction completed = Transaction.builder()
                .id("tx-1").paymentId("payment-1")
                .paymentType(PaymentType.TRANSFER).paymentStatus(PaymentStatus.COMPLETED)
                .transactionType(TransactionType.CREDIT).status(TransactionStatus.COMPLETED)
                .build();
        TransactionDto completedDto = new TransactionDto(
                "tx-1", "user-1", "payment-1", "source-1", "destination-1",
                new BigDecimal("100.00"), "RUB", TransactionType.CREDIT, TransactionStatus.COMPLETED
        );
        when(objectMapper.convertValue(dto, TransactionDto.class)).thenReturn(dto);
        when(transactionMapper.fromResponse(
                dto, TransactionStatus.COMPLETED, PaymentType.TRANSFER, PaymentStatus.COMPLETED
        )).thenReturn(completed);
        when(transactionMapper.toDto(completed)).thenReturn(completedDto);

        service.processResponse(List.of(message));

        verify(transactionJdbcRepository).updateBatch(List.of(completed));
        verify(outboxService).saveOutbox(
                List.of(completed), List.of(completedDto), OutboxMessageType.TRANSACTION_RESPONSE
        );
    }
}
