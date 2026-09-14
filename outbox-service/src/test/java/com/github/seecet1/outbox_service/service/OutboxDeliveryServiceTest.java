package com.github.seecet1.outbox_service.service;

import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.entity.InvoiceOutbox;
import com.github.seecet1.outbox_service.entity.PaymentOutbox;
import com.github.seecet1.outbox_service.entity.TransactionOutbox;
import com.github.seecet1.outbox_service.producer.InvoiceOutboxKafkaProducerService;
import com.github.seecet1.outbox_service.producer.PaymentMessageKafkaProducerService;
import com.github.seecet1.outbox_service.producer.TransactionOutboxKafkaProducerService;
import com.github.seecet1.outbox_service.repository.InvoiceOutboxRepository;
import com.github.seecet1.outbox_service.repository.PaymentOutboxRepository;
import com.github.seecet1.outbox_service.repository.TransactionOutboxRepository;
import com.github.seecet1.outbox_service.service.impl.InvoiceOutboxServiceImpl;
import com.github.seecet1.outbox_service.service.impl.PaymentOutboxServiceImpl;
import com.github.seecet1.outbox_service.service.impl.TransactionOutboxServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxDeliveryServiceTest {

    @Mock private PaymentOutboxRepository paymentRepository;
    @Mock private PaymentMessageKafkaProducerService paymentProducer;
    @Mock private TransactionOutboxRepository transactionRepository;
    @Mock private TransactionOutboxKafkaProducerService transactionProducer;
    @Mock private InvoiceOutboxRepository invoiceRepository;
    @Mock private InvoiceOutboxKafkaProducerService invoiceProducer;

    @Test
    void paymentBatchMarksSuccessAndReleasesFailure() {
        PaymentOutbox success = PaymentOutbox.builder().id("payment-outbox-1").build();
        PaymentOutbox failure = PaymentOutbox.builder().id("payment-outbox-2").build();
        when(paymentRepository.claimBatch(eq(300), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of(success, failure));
        when(paymentProducer.sendBatch(List.of(success, failure))).thenReturn(List.of(
                new KafkaSendResult(success.getId(), true, null),
                new KafkaSendResult(failure.getId(), false, new RuntimeException("kafka unavailable"))
        ));
        PaymentOutboxServiceImpl service = new PaymentOutboxServiceImpl(paymentRepository, paymentProducer);
        configure(service);

        service.getAndSendInKafka();

        verify(paymentRepository).markProcessed(eq(success.getId()), any(Instant.class));
        verify(paymentRepository).releaseForRetry(failure.getId(), "kafka unavailable");
    }

    @Test
    void transactionBatchKeepsEntityForAtomicProcessingStatusUpdate() {
        TransactionOutbox event = TransactionOutbox.builder()
                .id("transaction-outbox-1").transactionId("tx-1").build();
        when(transactionRepository.claimBatch(eq(300), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of(event));
        when(transactionProducer.sendBatch(List.of(event)))
                .thenReturn(List.of(new KafkaSendResult(event.getId(), true, null)));
        TransactionOutboxServiceImpl service = new TransactionOutboxServiceImpl(
                transactionRepository, transactionProducer
        );
        configure(service);

        service.getAndSendInKafka();

        verify(transactionRepository).markProcessed(eq(event), any(Instant.class));
        verify(transactionRepository, never()).releaseForRetry(any(), any());
    }

    @Test
    void invoiceBatchUpdatesSuccessfulAndFailedRowsInJdbcBatches() {
        InvoiceOutbox success = InvoiceOutbox.builder().id("invoice-outbox-1").build();
        InvoiceOutbox failure = InvoiceOutbox.builder().id("invoice-outbox-2").build();
        when(invoiceRepository.claimBatch(eq(300), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of(success, failure));
        when(invoiceProducer.sendBatch(List.of(success, failure))).thenReturn(List.of(
                new KafkaSendResult(success.getId(), true, null),
                new KafkaSendResult(failure.getId(), false, new RuntimeException("timeout"))
        ));
        InvoiceOutboxServiceImpl service = new InvoiceOutboxServiceImpl(invoiceRepository, invoiceProducer);
        configure(service);

        service.getAndSendInKafka();

        verify(invoiceRepository).markProcessedBatch(eq(List.of(success.getId())), any(Instant.class));
        verify(invoiceRepository).releaseForRetryBatch(List.of(
                new InvoiceOutboxRepository.RetryUpdate(failure.getId(), "timeout")
        ));
    }

    @Test
    void emptyClaimDoesNotCallKafka() {
        when(paymentRepository.claimBatch(eq(300), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of());
        PaymentOutboxServiceImpl service = new PaymentOutboxServiceImpl(paymentRepository, paymentProducer);
        configure(service);

        service.getAndSendInKafka();

        verify(paymentProducer, never()).sendBatch(any());
    }

    private static void configure(Object service) {
        ReflectionTestUtils.setField(service, "limit", 300);
        ReflectionTestUtils.setField(service, "leaseDuration", Duration.ofMinutes(5));
    }
}
