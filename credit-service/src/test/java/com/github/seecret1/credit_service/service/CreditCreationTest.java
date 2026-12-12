package com.github.seecret1.credit_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.credit_service.dto.order.BaseMessage;
import com.github.seecret1.credit_service.dto.order.OrderCreditDto;
import com.github.seecret1.credit_service.dto.request.CreditCreateRequest;
import com.github.seecret1.credit_service.entity.Credit;
import com.github.seecret1.credit_service.entity.enums.CreditStatus;
import com.github.seecret1.credit_service.entity.enums.CreditType;
import com.github.seecret1.credit_service.entity.enums.OrderStatus;
import com.github.seecret1.credit_service.entity.enums.OrderType;
import com.github.seecret1.credit_service.kafka.producer.CreditMessageKafkaProducerService;
import com.github.seecret1.credit_service.mapper.CreditMapper;
import com.github.seecret1.credit_service.repository.CreditRepository;
import com.github.seecret1.credit_service.service.impl.CreditServiceImpl;
import com.github.seecret1.credit_service.service.processing.impl.CreditProcessingServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreditCreationTest {

    private final CreditRepository repository = mock(CreditRepository.class);
    private final CreditMessageKafkaProducerService producer = mock(CreditMessageKafkaProducerService.class);
    private final CreditNotificationService notifications = mock(CreditNotificationService.class);
    private final CreditServiceImpl service =
            new CreditServiceImpl(producer, repository, new CreditMapper(), notifications);

    @Test
    void savesCreditWithOwnerBeforeSendingOrder() {
        when(repository.saveAndFlush(any())).thenAnswer(call -> {
            Credit credit = call.getArgument(0);
            credit.setId("credit");
            credit.setCreatedAt(Instant.now());
            return credit;
        });

        var result = service.create(
                new CreditCreateRequest(CreditType.CASH, new BigDecimal("100000"), "RUB", "loan"),
                "user"
        );

        var entityCapture = ArgumentCaptor.forClass(Credit.class);
        var messageCapture = ArgumentCaptor.forClass(OrderCreditDto.class);
        var sequence = inOrder(repository, producer);
        sequence.verify(repository).saveAndFlush(entityCapture.capture());
        sequence.verify(producer).sendWithWait(messageCapture.capture());

        assertThat(entityCapture.getValue().getUserId()).isEqualTo("user");
        assertThat(entityCapture.getValue().getDeleted()).isFalse();
        assertThat(result.status()).isEqualTo(CreditStatus.PENDING);
        assertThat(messageCapture.getValue().getCreditId()).isEqualTo("credit");
        assertThat(messageCapture.getValue().getUserId()).isEqualTo("user");
        assertThat(messageCapture.getValue().getCreditLimit()).isEqualByComparingTo("100000");
        assertThat(messageCapture.getValue().getOrderType()).isEqualTo(OrderType.CREDIT);
    }

    @Test
    void successfulOrderResponseLinksInvoiceAndIsIdempotent() {
        Credit credit = pendingCredit();

        service.processOrderResponse(CreditStatus.ACTIVE, "credit", "user", "invoice");
        service.processOrderResponse(CreditStatus.ACTIVE, "credit", "user", "invoice");

        assertThat(credit.getStatus()).isEqualTo(CreditStatus.ACTIVE);
        assertThat(credit.getInvoiceId()).isEqualTo("invoice");
        verify(repository, times(1)).save(credit);
    }

    @Test
    void rejectsSuccessfulResponseWithoutInvoiceOrForAnotherUser() {
        pendingCredit();

        assertThatThrownBy(() -> service.processOrderResponse(CreditStatus.ACTIVE, "credit", "user", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.processOrderResponse(CreditStatus.ACTIVE, "credit", "other", "invoice"))
                .isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void processingExtractsInvoiceIdFromKafkaPayload() {
        CreditService creditService = mock(CreditService.class);
        var processing = new CreditProcessingServiceImpl(creditService, new ObjectMapper());
        var message = BaseMessage.builder()
                .productId("credit")
                .userId("user")
                .status(OrderStatus.SUCCESS)
                .data(Map.of("invoiceId", "invoice"))
                .build();

        processing.processOrderResponse(message);

        verify(creditService).processOrderResponse(CreditStatus.ACTIVE, "credit", "user", "invoice");
    }

    private Credit pendingCredit() {
        Credit credit = Credit.builder()
                .id("credit")
                .userId("user")
                .status(CreditStatus.PENDING)
                .build();
        when(repository.findById("credit")).thenReturn(Optional.of(credit));
        return credit;
    }
}
