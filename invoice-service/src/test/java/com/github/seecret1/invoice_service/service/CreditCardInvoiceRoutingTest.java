package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.config.CardLimitsConfig;
import com.github.seecret1.invoice_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.dto.request.CreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.invoice_service.mapper.*;
import com.github.seecret1.invoice_service.service.process.impl.InvoiceProcessingImpl;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.math.BigDecimal;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CreditCardInvoiceRoutingTest {
    private final CardInvoiceService cards = mock(CardInvoiceService.class);
    private final CreditInvoiceService credits = mock(CreditInvoiceService.class);
    private final CardLimitsConfig limits = mock(CardLimitsConfig.class);
    private final OrderMessageKafkaProducerService messages = mock(OrderMessageKafkaProducerService.class);
    private final KafkaProperties properties = new KafkaProperties();
    private final InvoiceProcessingImpl service = new InvoiceProcessingImpl(messages, limits, cards, credits,
            properties, new CardInvoiceMapper(), new InvoiceMapper());

    private OrderInvoiceDto request(OrderType type) {
        properties.setTranslateTopic("created");
        properties.setResponseOrdersTopic("checked");
        return OrderInvoiceDto.builder().orderType(type).invoiceType(InvoiceType.CREDIT)
                .productType(type == OrderType.CARD ? "CREDIT" : "CASH")
                .productId("product").orderId("order").traceId("trace").userId("user")
                .currency("RUB").balance(BigDecimal.ZERO)
                .creditLimit(type == OrderType.CREDIT ? new BigDecimal("100000") : null).build();
    }

    @ParameterizedTest
    @EnumSource(value = OrderType.class, names = {"CARD", "CREDIT"})
    void sharedCreditAccountPreservesProductAndLimitSource(OrderType type) {
        when(limits.getMaxLimitForType(InvoiceType.CREDIT)).thenReturn(new BigDecimal("500000"));
        when(credits.create(any())).thenAnswer(call -> {
            CreditInvoiceCreateRequest dto = call.getArgument(0);
            assertThat(dto.creditId()).isEqualTo("product");
            assertThat(dto.creditType()).isEqualTo(type == OrderType.CARD ? CreditType.CARD : CreditType.CASH);
            assertThat(dto.creditLimit()).isEqualByComparingTo(type == OrderType.CARD ? "500000" : "100000");
            var mapper = new CreditInvoiceMapper();
            var entity = mapper.toEntity(dto);
            entity.setId("invoice");
            return mapper.toResponse(entity);
        });
        service.createInvoice(request(type));
        verify(credits).create(any());
        verifyNoInteractions(cards);
        if (type == OrderType.CREDIT) verifyNoInteractions(limits);
        verify(messages).sendWithWait(eq("created"), argThat(message ->
                message.getOrderType() == type && message.getAuthor() == MessageAuthor.CREDIT
                        && message.getOrderId().equals("order") && message.getProductId().equals("invoice")));
    }

    @ParameterizedTest
    @EnumSource(value = OrderType.class, names = {"CARD", "CREDIT"})
    void creditAccountCheckPreservesOriginalOrderType(OrderType type) {
        when(credits.findByUserId("user")).thenReturn(List.of());
        service.processOrder(request(type));
        verify(messages).sendWithWait(eq("checked"), argThat(message -> message.getOrderType() == type
                && message.getAuthor() == MessageAuthor.CREDIT && message.getProductId().equals("product")));
        verifyNoInteractions(cards);
    }
}
