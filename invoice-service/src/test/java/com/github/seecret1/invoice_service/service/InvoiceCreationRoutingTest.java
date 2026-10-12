package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.config.CardLimitsConfig;
import com.github.seecret1.invoice_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.invoice_service.dto.message.BaseMessage;
import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.dto.response.CardInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.CreditInvoiceResponse;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.invoice_service.mapper.CardInvoiceMapper;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import com.github.seecret1.invoice_service.service.process.InvoiceProcessingImpl;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class InvoiceCreationRoutingTest {
    private final CardInvoiceService cards = mock(CardInvoiceService.class);
    private final CreditInvoiceService credits = mock(CreditInvoiceService.class);
    private final OrderMessageKafkaProducerService messages = mock(OrderMessageKafkaProducerService.class);
    private final CardLimitsConfig limits = mock(CardLimitsConfig.class);
    private final KafkaProperties properties = new KafkaProperties();
    private final InvoiceProcessingImpl service = new InvoiceProcessingImpl(messages, limits, cards, credits,
            properties, new CardInvoiceMapper(), new InvoiceMapper());

    @ParameterizedTest
    @EnumSource(CardType.class)
    void createsTheCorrectAccountForEveryCardType(CardType cardType) {
        properties.setTranslateTopic("created");
        InvoiceType invoiceType = InvoiceType.valueOf(cardType.name());
        var spendingLimit = new BigDecimal("500000");
        var commissionLimit = new BigDecimal("100000");
        when(limits.getMaxLimitForType(invoiceType)).thenReturn(spendingLimit);
        when(limits.getCommissionLimitForType(invoiceType)).thenReturn(commissionLimit);
        when(cards.create(any())).thenAnswer(call -> {
            var request = (com.github.seecret1.invoice_service.dto.request.CardInvoiceCreateRequest) call.getArgument(0);
            assertThat(request.cardId()).isEqualTo("card");
            assertThat(request.invoiceType()).isEqualTo(invoiceType);
            assertThat(request.spendingLimit()).isEqualByComparingTo(spendingLimit);
            assertThat(request.freeLimit()).isEqualByComparingTo(commissionLimit);
            return new CardInvoiceResponse("invoice", "card", invoiceType, "number", "RUB",
                    InvoiceStatus.ACTIVE, BigDecimal.ZERO, false, null, null, null, null,
                    spendingLimit, commissionLimit);
        });
        when(credits.create(any())).thenAnswer(call -> {
            var request = (com.github.seecret1.invoice_service.dto.request.CreditInvoiceCreateRequest) call.getArgument(0);
            assertThat(request.creditId()).isEqualTo("card");
            assertThat(request.creditType()).isEqualTo(CreditType.CARD);
            assertThat(request.creditLimit()).isEqualByComparingTo(spendingLimit);
            return new CreditInvoiceResponse("invoice", null, "card", CreditType.CARD, "number", "RUB",
                    InvoiceStatus.ACTIVE, BigDecimal.ZERO, false, null, null, null, null, spendingLimit);
        });

        service.createInvoice(OrderInvoiceDto.builder()
                .traceId("trace").userId("user").orderId("order").productId("card")
                .productType(cardType.name()).orderType(OrderType.CARD).invoiceType(invoiceType)
                .currency("RUB").balance(BigDecimal.ZERO).build());

        if (cardType == CardType.CREDIT) {
            verify(credits).create(any());
            verifyNoInteractions(cards);
        } else {
            verify(cards).create(any());
            verifyNoInteractions(credits);
        }
        var response = ArgumentCaptor.forClass(BaseMessage.class);
        verify(messages).sendWithWait(eq("created"), response.capture());
        assertThat(response.getValue().getProductId()).isEqualTo("invoice");
        assertThat(response.getValue().getOrderId()).isEqualTo("order");
        assertThat(response.getValue().getStatus()).isEqualTo(OrderStatus.SUCCESS);
    }
}
