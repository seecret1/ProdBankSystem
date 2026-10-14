package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.config.CreditLimitsConfig;
import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.entity.OrderCredit;
import com.github.seecret1.order_service.entity.enums.CreditType;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.entity.enums.OrderType;
import com.github.seecret1.order_service.exception.CreditLimitExceededException;
import com.github.seecret1.order_service.kafka.producer.OrderInvoiceRequestKafkaProducerService;
import com.github.seecret1.order_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.order_service.mapper.OrderCreditManualMapper;
import com.github.seecret1.order_service.repository.OrderCreditRepository;
import com.github.seecret1.order_service.service.processed.impl.OrderCreditMessagesServiceImpl;
import com.github.seecret1.order_service.service.processed.impl.OrderCreditProcessingImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CreditLimitValidationTest {

    private final OrderMessagesService<OrderCreditDto> messages = mock(OrderMessagesService.class);
    private final CreditLimitsConfig limits = new CreditLimitsConfig();
    private final OrderCreditProcessingImpl service = new OrderCreditProcessingImpl(messages, limits);

    @BeforeEach
    void setUp() {
        limits.setMaxLimit(new BigDecimal("500000"));
    }

    @Test
    void acceptsRequestedLimitAtConfiguredMaximum() {
        OrderCreditDto request = request("500000");

        service.processOrder(request);

        verify(messages).saveOrder(request);
        verify(messages, never()).processingError(any(), any());
    }

    @Test
    void rejectsRequestedLimitAboveConfiguredMaximum() {
        OrderCreditDto request = request("500000.01");

        service.processOrder(request);

        var exception = ArgumentCaptor.forClass(Exception.class);
        verify(messages).processingError(eq(request), exception.capture());
        assertThat(exception.getValue()).isInstanceOf(CreditLimitExceededException.class);
        verify(messages, never()).saveOrder(any());
    }

    @Test
    void limitExceededIsReturnedToCreditServiceAsRejected() {
        var invoices = mock(OrderInvoiceRequestKafkaProducerService.class);
        var responses = mock(OrderMessageKafkaProducerService.class);
        var repository = mock(OrderCreditRepository.class);
        var properties = new KafkaProperties();
        properties.setCreditsTopic("credits");
        var messageService = new OrderCreditMessagesServiceImpl(
                invoices,
                responses,
                properties,
                repository,
                new OrderCreditManualMapper()
        );

        messageService.processingError(
                request("500000.01"),
                new CreditLimitExceededException("limit exceeded")
        );

        var order = ArgumentCaptor.forClass(OrderCredit.class);
        verify(repository).save(order.capture());
        assertThat(order.getValue().getStatus()).isEqualTo(OrderStatus.REJECTED);
        verify(responses).sendWithWait(eq("credits"), argThat((BaseMessage response) ->
                response.getStatus() == OrderStatus.REJECTED
                        && response.getProductId().equals("credit")
        ));
        verifyNoInteractions(invoices);
    }

    private OrderCreditDto request(String creditLimit) {
        return OrderCreditDto.builder()
                .traceId("trace")
                .userId("user")
                .creditId("credit")
                .creditType(CreditType.CASH)
                .creditLimit(new BigDecimal(creditLimit))
                .currency("RUB")
                .balance(new BigDecimal(creditLimit))
                .orderType(OrderType.CREDIT)
                .build();
    }
}
