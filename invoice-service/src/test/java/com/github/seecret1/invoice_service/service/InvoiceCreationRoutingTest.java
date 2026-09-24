package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.config.CardLimitsConfig;
import com.github.seecret1.invoice_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.dto.message.BaseMessage;
import com.github.seecret1.invoice_service.dto.request.*;
import com.github.seecret1.invoice_service.dto.response.CreditInvoiceResponse;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.invoice_service.mapper.*;
import com.github.seecret1.invoice_service.service.process.InvoiceProcessingImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import java.math.BigDecimal;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoiceCreationRoutingTest {
    private final DebitInvoiceService debit = mock(DebitInvoiceService.class);
    private final CreditInvoiceService credit = mock(CreditInvoiceService.class);
    private final OrderMessageKafkaProducerService producer = mock(OrderMessageKafkaProducerService.class);
    private final CardLimitsConfig limits = mock(CardLimitsConfig.class);
    private final KafkaProperties properties = new KafkaProperties();
    private final DebitInvoiceMapper debitMapper = new DebitInvoiceMapper();
    private final CreditInvoiceMapper creditMapper = new CreditInvoiceMapper();
    private final InvoiceProcessingImpl service = new InvoiceProcessingImpl(producer, limits, debit, credit,
            properties, debitMapper, new InvoiceMapper());

    private OrderInvoiceDto request(OrderType type, String productType) {
        properties.setTranslateTopic("translate-orders");
        properties.setResponseOrdersTopic("response-orders");
        return OrderInvoiceDto.builder().traceId("trace").userId("user").orderId("order")
                .productId("product").productType(productType).orderType(type).currency("RUB")
                .balance(type == OrderType.CREDIT ? new BigDecimal("100000") : BigDecimal.ZERO).build();
    }

    @ParameterizedTest
    @EnumSource(CardType.class)
    void createsCorrectInvoiceForEveryCardType(CardType type) {
        when(limits.getMaxLimitForType(type)).thenReturn(new BigDecimal("500000"));
        when(limits.getCommissionLimitForType(type)).thenReturn(new BigDecimal("100000"));
        when(debit.create(any())).thenAnswer(call -> {
            var entity = debitMapper.toEntity(call.getArgument(0));
            entity.setId("invoice");
            assertThat(entity.getCardType()).isEqualTo(type);
            return debitMapper.toResponse(entity);
        });
        when(credit.create(any())).thenAnswer(call -> {
            CreditInvoiceCreateRequest dto = call.getArgument(0);
            assertThat(dto.cardId()).isEqualTo("product");
            assertThat(dto.creditId()).isNull();
            var entity = creditMapper.toEntity(dto);
            assertThat(entity.getCreditInvoiceType()).isEqualTo(CreditInvoiceType.CARD);
            entity.setId("invoice");
            return creditMapper.toResponse(entity);
        });
        service.createInvoice(request(OrderType.CARD, type.name()));
        if (type == CardType.CREDIT) {
            verify(credit).create(any());
            verifyNoInteractions(debit);
        } else {
            verify(debit).create(any());
            verifyNoInteractions(credit);
        }
        verifyResponse(MessageAuthor.CARD);
    }

    @Test
    void createsLoanInvoiceWithRealCreditIdAndRequestedLimit() {
        when(credit.createLoan(any())).thenAnswer(call -> {
            LoanInvoiceCreateRequest dto = call.getArgument(0);
            assertThat(dto.creditId()).isEqualTo("product");
            assertThat(dto.creditLimit()).isEqualByComparingTo("100000");
            var entity = creditMapper.toEntity(dto);
            assertThat(entity.getCardId()).isNull();
            assertThat(entity.getCreditInvoiceType()).isEqualTo(CreditInvoiceType.CASH_LOAN);
            assertThat(entity.getBalance()).isZero();
            entity.setId("invoice");
            return creditMapper.toResponse(entity);
        });
        service.createInvoice(request(OrderType.CREDIT, "CASH_LOAN"));
        verify(credit).createLoan(any());
        verify(credit, never()).create(any());
        verifyNoInteractions(debit, limits);
        verifyResponse(MessageAuthor.CREDIT);
    }

    @Test
    void invoiceCheckPreservesCreditAuthorAndProductId() {
        when(credit.findByUserId("user")).thenReturn(List.of());
        service.processOrder(request(OrderType.CREDIT, "CASH_LOAN"));
        var capture = ArgumentCaptor.forClass(BaseMessage.class);
        verify(producer).sendWithWait(eq("response-orders"), capture.capture());
        assertThat(capture.getValue().getAuthor()).isEqualTo(MessageAuthor.CREDIT);
        assertThat(capture.getValue().getProductId()).isEqualTo("product");
        verifyNoInteractions(debit);
    }

    @Test
    void invoiceCheckReturnsOnlyInvoiceOfRequestedCredit() {
        var matching = new CreditInvoiceResponse(
                "invoice", null, "product", null, "N1", "RUB", InvoiceStatus.ACTIVE,
                BigDecimal.ZERO, false, null, null, null, null, new BigDecimal("100000"));
        var unrelated = new CreditInvoiceResponse(
                "other-invoice", null, "other-credit", null, "N2", "RUB", InvoiceStatus.ACTIVE,
                BigDecimal.ZERO, false, null, null, null, null, new BigDecimal("100000"));
        when(credit.findByUserId("user")).thenReturn(List.of(unrelated, matching));

        service.processOrder(request(OrderType.CREDIT, "CASH_LOAN"));

        var capture = ArgumentCaptor.forClass(BaseMessage.class);
        verify(producer).sendWithWait(eq("response-orders"), capture.capture());
        assertThat((List<?>) capture.getValue().getData()).hasSize(1);
        assertThat(((List<?>) capture.getValue().getData()).get(0))
                .extracting("id").isEqualTo("invoice");
    }

    @Test
    void invalidLoanLimitDoesNotCreateInvoice() {
        var request = request(OrderType.CREDIT, "CASH_LOAN");
        request.setBalance(BigDecimal.ZERO);
        assertThatThrownBy(() -> service.createInvoice(request)).isInstanceOf(RuntimeException.class);
        verifyNoInteractions(debit, credit, producer);
    }

    private void verifyResponse(MessageAuthor author) {
        var capture = ArgumentCaptor.forClass(BaseMessage.class);
        verify(producer).sendWithWait(eq("translate-orders"), capture.capture());
        var message = capture.getValue();
        assertThat(message.getAuthor()).isEqualTo(author);
        assertThat(message.getOrderId()).isEqualTo("order");
        assertThat(message.getTraceId()).isEqualTo("trace");
        assertThat(message.getProductId()).isEqualTo("invoice");
        assertThat(message.getStatus()).isEqualTo(OrderStatus.SUCCESS);
    }
}
