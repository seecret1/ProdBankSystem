package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.entity.*;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.repository.*;
import com.github.seecret1.invoice_service.service.impl.InvoiceCardActionServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Stream;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoiceCardActionServiceTest {
    @ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(CardAction.class)
    void actionRetainsStringJsonContract(CardAction action) throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();
        var dto = request(action.name(), InvoiceType.DEBIT);
        String json = mapper.writeValueAsString(dto);
        assertThat(mapper.readTree(json).get("action").asText()).isEqualTo(action.name());
        var restored = mapper.readValue(json, OrderInvoiceDto.class);
        assertThat(restored.getAction()).isEqualTo(action);
        assertThatCode(restored::validateAction).doesNotThrowAnyException();
    }

    @Test void unknownActionIsRejectedDuringDeserialization() {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        assertThatThrownBy(() -> mapper.readValue("{\"action\":\"UNKNOWN\"}", OrderInvoiceDto.class))
                .isInstanceOf(com.fasterxml.jackson.databind.exc.InvalidFormatException.class);
    }

    @Test void actionAndExtensionDateAreRequired() {
        var dto = request("EXTENDING", InvoiceType.DEBIT);
        dto.setDateExpiry(null);
        assertThatThrownBy(dto::validateAction).isInstanceOf(RuntimeException.class);
        dto.setAction(null);
        assertThatThrownBy(dto::validateAction).isInstanceOf(RuntimeException.class);
    }

    private final InvoiceRepository invoices = mock(InvoiceRepository.class);
    private final InvoiceCardActionRepository actions = mock(InvoiceCardActionRepository.class);
    private final InvoiceCardActionService service = new InvoiceCardActionServiceImpl(invoices, actions,
            new com.github.seecret1.invoice_service.mapper.InvoiceCardActionMapper(),
            new com.github.seecret1.invoice_service.mapper.InvoiceMapper());

    private OrderInvoiceDto request(String action, InvoiceType type) {
        return OrderInvoiceDto.builder().traceId("operation").orderId("operation").userId("owner")
                .orderType(OrderType.CARD).invoiceType(type).productId("card").invoiceId("invoice")
                .action(CardAction.valueOf(action)).dateExpiry("EXTENDING".equals(action) ? LocalDate.now().plusYears(2) : null).build();
    }

    private CardInvoice cardInvoice() {
        var invoice = CardInvoice.builder().id("invoice").cardId("card").userId("owner").invoiceType(InvoiceType.DEBIT)
                .status(InvoiceStatus.ACTIVE).balance(BigDecimal.ZERO).deleted(false).build();
        when(invoices.findByIdForUpdate("invoice")).thenReturn(Optional.of(invoice));
        return invoice;
    }


    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("invoiceTypesAndActions")
    void everyActionWorksForEveryCardAccountType(InvoiceType type, CardAction action) {
        Invoice invoice;
        if (type == InvoiceType.CREDIT) {
            var credit = CreditInvoice.builder().id("invoice").creditId("card").userId("owner")
                    .creditType(CreditType.CARD).invoiceType(InvoiceType.CREDIT).status(InvoiceStatus.ACTIVE)
                    .balance(BigDecimal.ZERO).deleted(false).build();
            when(invoices.findByIdForUpdate("invoice")).thenReturn(Optional.of(credit));
            invoice = credit;
        } else {
            var card = CardInvoice.builder().id("invoice").cardId("card").userId("owner")
                    .invoiceType(type).status(InvoiceStatus.ACTIVE)
                    .balance(BigDecimal.ZERO).deleted(false).build();
            when(invoices.findByIdForUpdate("invoice")).thenReturn(Optional.of(card));
            invoice = card;
        }

        var result = service.apply(request(action.name(), type));

        assertThat(result.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ACTIVE);
    }

    @Test void creditCardCanBeExtendedButCashLoanCannot() {
        var invoice = CreditInvoice.builder().id("invoice").creditId("card").userId("owner").creditType(CreditType.CARD)
                .invoiceType(InvoiceType.CREDIT).status(InvoiceStatus.ACTIVE).balance(BigDecimal.ZERO).deleted(false).build();
        when(invoices.findByIdForUpdate("invoice")).thenReturn(Optional.of(invoice));
        assertThat(service.apply(request("EXTENDING", InvoiceType.CREDIT)).getStatus()).isEqualTo(OrderStatus.SUCCESS);
        invoice.setCreditType(CreditType.CASH);
        invoice.setStatus(InvoiceStatus.ACTIVE);
        assertThat(service.apply(request("EXTENDING", InvoiceType.CREDIT)).getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ACTIVE);
    }

    @Test void extensionCheckIncludesAllAvailableAccountKinds() {
        var invoice = cardInvoice();
        var creditInvoice = CreditInvoice.builder().id("credit").creditId("loan").invoiceType(InvoiceType.CREDIT)
                .status(InvoiceStatus.ACTIVE).balance(BigDecimal.ZERO).deleted(false).build();
        when(invoices.findByUserIdAndDeletedFalse("owner")).thenReturn(List.of(invoice, creditInvoice));
        var result = service.check(request("EXTENDING", InvoiceType.DEBIT));
        assertThat((List<?>) result.getData()).hasSize(2);
        var responses = (List<?>) result.getData();
        assertThat(responses.get(0)).isInstanceOf(com.github.seecret1.invoice_service.dto.response.InvoiceResponse.class);
        var debit = (com.github.seecret1.invoice_service.dto.response.InvoiceResponse) responses.get(0);
        var credit = (com.github.seecret1.invoice_service.dto.response.InvoiceResponse) responses.get(1);
        assertThat(debit.cardId()).isEqualTo("card");
        assertThat(debit.productType()).isEqualTo(InvoiceType.DEBIT);
        assertThat(debit.status()).isEqualTo(InvoiceStatus.ACTIVE);
        assertThat(debit.balance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(credit.cardId()).isEqualTo("loan");
        assertThat(credit.productType()).isEqualTo(InvoiceType.CREDIT);
        assertThat(credit.deleted()).isFalse();
        verify(invoices).findByUserIdAndDeletedFalse("owner");
    }

    @Test void extensionDoesNotCreateAccountOrChangeItsStatus() {
        var invoice = cardInvoice();
        assertThat(service.apply(request("EXTENDING", InvoiceType.DEBIT)).getStatus()).isEqualTo(OrderStatus.SUCCESS);
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ACTIVE);
        verify(invoices, never()).save(any());
    }



    @Test void anotherOwnersInvoiceIsRejected() {
        var invoice = cardInvoice();
        invoice.setUserId("other");
        assertThat(service.apply(request("EXTENDING", InvoiceType.DEBIT)).getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ACTIVE);
    }

    private static Stream<Arguments> invoiceTypesAndActions() {
        return Stream.of(InvoiceType.values()).flatMap(type ->
                Stream.of(CardAction.values()).map(action -> Arguments.of(type, action)));
    }
}
