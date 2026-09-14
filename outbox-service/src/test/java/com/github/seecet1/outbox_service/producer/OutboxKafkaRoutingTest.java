package com.github.seecet1.outbox_service.producer;

import com.github.seecet1.outbox_service.config.kafka.properties.KafkaProperties;
import com.github.seecet1.outbox_service.dto.message.TransactionMessage;
import com.github.seecet1.outbox_service.entity.InvoiceOutbox;
import com.github.seecet1.outbox_service.entity.PaymentOutbox;
import com.github.seecet1.outbox_service.entity.TransactionOutbox;
import com.github.seecet1.outbox_service.entity.enums.OutboxMessageType;
import com.github.seecet1.outbox_service.mapper.ManualMapper;
import com.github.seecet1.outbox_service.producer.impl.InvoiceOutboxKafkaProducerServiceImpl;
import com.github.seecet1.outbox_service.producer.impl.PaymentMessageKafkaProducerServiceImpl;
import com.github.seecet1.outbox_service.producer.impl.TransactionOutboxKafkaProducerServiceImpl;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxKafkaRoutingTest {

    @Mock private ManualMapper mapper;
    @Mock private KafkaTemplate<String, TransactionMessage> kafkaTemplate;

    private KafkaProperties properties;

    @BeforeEach
    void setUp() {
        properties = new KafkaProperties();
        properties.setTransactionTopic("transaction-request");
        properties.setInvoiceTopic("invoice-transaction");
        properties.setPaymentTopic("payment");
        properties.setResponseTopic("transaction-response");
        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
    }

    @Test
    void paymentOutboxRoutesToTransactionService() {
        PaymentOutbox event = PaymentOutbox.builder().id("payment-outbox-1").build();
        TransactionMessage message = TransactionMessage.builder().traceId(event.getId()).build();
        when(mapper.toTransactionMessage(event)).thenReturn(message);

        new PaymentMessageKafkaProducerServiceImpl(mapper, properties, kafkaTemplate)
                .sendBatch(List.of(event));

        ProducerRecord<String, TransactionMessage> record = capturedRecord();
        assertThat(record.topic()).isEqualTo("transaction-request");
        assertThat(record.key()).isEqualTo(event.getId());
    }

    @Test
    void transactionRequestAndResponseRouteToDifferentServices() {
        TransactionOutbox request = TransactionOutbox.builder()
                .id("transaction-request-outbox").transactionId("tx-1")
                .messageType(OutboxMessageType.TRANSACTION_REQUEST).build();
        TransactionOutbox response = TransactionOutbox.builder()
                .id("transaction-response-outbox").transactionId("tx-2")
                .messageType(OutboxMessageType.TRANSACTION_RESPONSE).build();
        when(mapper.toTransactionMessage(request)).thenReturn(new TransactionMessage());
        when(mapper.toTransactionMessage(response)).thenReturn(new TransactionMessage());

        new TransactionOutboxKafkaProducerServiceImpl(mapper, properties, kafkaTemplate)
                .sendBatch(List.of(request, response));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<ProducerRecord<String, TransactionMessage>> captor =
                ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate, org.mockito.Mockito.times(2)).send(captor.capture());
        assertThat(captor.getAllValues()).extracting(ProducerRecord::topic)
                .containsExactly("invoice-transaction", "payment");
    }

    @Test
    void invoiceOutboxRoutesBackToTransactionService() {
        InvoiceOutbox event = InvoiceOutbox.builder().id("invoice-outbox-1").build();
        when(mapper.toTransactionMessage(event)).thenReturn(new TransactionMessage());

        new InvoiceOutboxKafkaProducerServiceImpl(mapper, properties, kafkaTemplate)
                .sendBatch(List.of(event));

        ProducerRecord<String, TransactionMessage> record = capturedRecord();
        assertThat(record.topic()).isEqualTo("transaction-response");
        assertThat(record.key()).isEqualTo(event.getId());
    }

    private ProducerRecord<String, TransactionMessage> capturedRecord() {
        @SuppressWarnings("unchecked")
        ArgumentCaptor<ProducerRecord<String, TransactionMessage>> captor =
                ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());
        return captor.getValue();
    }
}
