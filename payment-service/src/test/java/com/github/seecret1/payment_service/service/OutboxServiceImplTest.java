package com.github.seecret1.payment_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.entity.Payment;
import com.github.seecret1.payment_service.entity.PaymentOutbox;
import com.github.seecret1.payment_service.entity.enums.PaymentStatus;
import com.github.seecret1.payment_service.entity.enums.PaymentType;
import com.github.seecret1.payment_service.repository.OutboxRepository;
import com.github.seecret1.payment_service.service.impl.OutboxServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutboxServiceImplTest {

    @Mock private OutboxRepository repository;
    @Mock private ObjectMapper objectMapper;
    @InjectMocks private OutboxServiceImpl service;

    @Test
    void savesPaymentOutboxWithPayloadExpectedByOutboxService() throws Exception {
        Payment payment = Payment.builder()
                .id("payment-1")
                .userId("user-1")
                .sourceInvoiceId("source-1")
                .destinationInvoiceId("destination-1")
                .amount(new BigDecimal("125.50"))
                .currency("RUB")
                .paymentType(PaymentType.TRANSFER)
                .status(PaymentStatus.CREATED)
                .build();
        PaymentResponse response = new PaymentResponse(
                "payment-1", "source-1", "destination-1",
                new BigDecimal("125.50"), PaymentType.TRANSFER, "RUB"
        );
        org.mockito.Mockito.when(objectMapper.writeValueAsString(response)).thenReturn("{\"id\":\"payment-1\"}");

        service.saveOutbox(payment, response);

        ArgumentCaptor<PaymentOutbox> captor = ArgumentCaptor.forClass(PaymentOutbox.class);
        verify(repository).save(captor.capture());
        PaymentOutbox outbox = captor.getValue();
        assertThat(outbox.getPaymentId()).isEqualTo("payment-1");
        assertThat(outbox.getStatus()).isEqualTo(PaymentStatus.CREATED);
        assertThat(outbox.getEventType()).isEqualTo(PaymentType.TRANSFER);
        assertThat(outbox.getPayload()).isEqualTo("{\"id\":\"payment-1\"}");
        assertThat(outbox.getRetryCount()).isZero();
        assertThat(outbox.getProcessedAt()).isNull();
    }
}
