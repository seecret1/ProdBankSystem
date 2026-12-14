package com.github.seecret1.invoice_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.enums.CreditType;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.entity.enums.OperationType;
import com.github.seecret1.invoice_service.entity.enums.OperationDirection;
import com.github.seecret1.invoice_service.entity.enums.PaymentStatus;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.repository.OperationRepository;
import com.github.seecret1.invoice_service.service.payment.impl.DebitPaymentServiceImpl;
import com.github.seecret1.invoice_service.service.payment.impl.TransferServiceImpl;
import com.github.seecret1.invoice_service.service.payment.operation.CreditInvoiceOperation;
import com.github.seecret1.invoice_service.service.payment.operation.DebitInvoiceOperation;
import com.github.seecret1.invoice_service.service.payment.operation.InvoiceOperationRegistry;
import com.github.seecret1.invoice_service.service.payment.InvoicePaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TransferServiceImplTest {

    private final InvoiceRepository invoiceRepository = mock(InvoiceRepository.class);

    private final OperationRepository operationRepository = mock(OperationRepository.class);

    private final InvoicePaymentService invoicePaymentService = new InvoicePaymentService(
            invoiceRepository,
            operationRepository,
            new InvoiceOperationRegistry(
                    new DebitInvoiceOperation(),
                    new CreditInvoiceOperation()
            ),
            new ObjectMapper()
    );

    @ParameterizedTest
    @CsvSource({
            "false,false,true", "false,true,true",
            "true,false,true", "true,true,true",
            "true,false,false", "false,false,false",
            "true,true,false", "false,true,false"
    })
    void processesInvoiceCombinations(
            boolean sourceCredit,
            boolean destinationCredit,
            boolean transfer
    ) {
        var sourceInvoice = createInvoice("a", sourceCredit);
        var destinationInvoice = createInvoice("b", destinationCredit);

        var result = transfer
                ? new TransferServiceImpl(invoicePaymentService).process(createMessage())
                : new DebitPaymentServiceImpl(invoicePaymentService).process(createMessage());

        assertThat(result.getStatus()).isEqualTo(transfer ? PaymentStatus.COMPLETED : PaymentStatus.PROCESSING);
        assertSourceInvoice(sourceInvoice, transfer);
        assertDestinationInvoice(destinationInvoice);
        assertThat(sourceInvoice.getOperation().getFullAmount()).isEqualByComparingTo("300");
        assertThat(sourceInvoice.getOperation().getCommissionAmount()).isEqualByComparingTo("0");
        assertThat(sourceInvoice.getOperation().getDirection()).isEqualTo(OperationDirection.EXPENSE);
        assertThat(destinationInvoice.getOperation().getDirection()).isEqualTo(OperationDirection.INCOME);
        verify(operationRepository).saveAll(any());
    }

    @Test
    void spendsOwnFundsBeforeCredit() {
        var sourceInvoice = (CreditInvoice) createInvoice("a", true);
        sourceInvoice.setBalance(new BigDecimal("100"));
        createInvoice("b", false);

        invoicePaymentService.process(createMessage(), OperationType.PAYMENT);

        assertThat(sourceInvoice.getBalance()).isEqualByComparingTo("0");
        assertThat(sourceInvoice.getUsedAmount()).isEqualByComparingTo("400");
        assertThat(sourceInvoice.getAvailableCredit()).isEqualByComparingTo("600");
    }

    @ParameterizedTest
    @CsvSource({
            "limit", "owner", "currency",
            "frozen", "deleted", "negative",
            "same", "cash", "inconsistent"
    })
    void rejectsWithoutChangingInvoices(String reason) {
        var sourceInvoice = (CreditInvoice) createInvoice("a", true);
        var destinationInvoice = createInvoice("b", false);
        var message = createMessage();

        configureInvalidTransaction(reason, sourceInvoice, destinationInvoice, message);

        assertThat(invoicePaymentService.process(message, OperationType.TRANSFER).getStatus())
                .isEqualTo(PaymentStatus.REJECTED);
        assertThat(sourceInvoice.getUsedAmount()).isEqualByComparingTo("200");
        assertThat(destinationInvoice.getBalance()).isEqualByComparingTo("1000");
        verifyNoInteractions(operationRepository);
        verify(invoiceRepository, never()).saveAll(any());
    }

    @Test
    void databaseFailuresPropagateForRollback() {
        createInvoice("a", true);
        createInvoice("b", false);
        when(operationRepository.saveAll(any()))
                .thenThrow(new DataAccessResourceFailureException("db"));

        assertThatThrownBy(() -> invoicePaymentService.process(
                createMessage(),
                OperationType.TRANSFER
        )).isInstanceOf(DataAccessException.class);
    }

    private Invoice createInvoice(String id, boolean credit) {
        Invoice invoice = credit ? createCreditInvoice() : createCardInvoice();
        invoice.setId(id);
        invoice.setUserId("owner");
        invoice.setCurrency("RUB");
        invoice.setDeleted(false);
        invoice.setStatus(InvoiceStatus.ACTIVE);
        when(invoiceRepository.findByIdForUpdate(id)).thenReturn(Optional.of(invoice));
        return invoice;
    }

    private CreditInvoice createCreditInvoice() {
        return CreditInvoice.builder()
                .creditType(CreditType.CARD)
                .invoiceType(InvoiceType.CREDIT)
                .creditLimit(new BigDecimal("1000"))
                .usedAmount(new BigDecimal("200"))
                .availableCredit(new BigDecimal("800"))
                .balance(BigDecimal.ZERO)
                .build();
    }

    private CardInvoice createCardInvoice() {
        return CardInvoice.builder()
                .invoiceType(InvoiceType.DEBIT)
                .balance(new BigDecimal("1000"))
                .freeLimit(new BigDecimal("1000"))
                .spendingLimit(new BigDecimal("1000"))
                .build();
    }

    private TransactionMessage createMessage() {
        return TransactionMessage.builder()
                .sourceInvoiceId("a")
                .destinationInvoiceId("b")
                .userId("owner")
                .amount(new BigDecimal("300"))
                .currency("RUB")
                .traceId("outbox-1")
                .data(Map.of("id", "transaction-1"))
                .build();
    }

    private void assertSourceInvoice(Invoice sourceInvoice, boolean transfer) {
        assertThat(sourceInvoice.getOperation().getTransactionId()).isEqualTo("transaction-1");
        assertThat(sourceInvoice.getOperation().getInvoiceId()).isEqualTo("a");
        if (sourceInvoice instanceof CreditInvoice creditInvoice) {
            assertThat(creditInvoice.getUsedAmount()).isEqualByComparingTo("500");
            assertThat(creditInvoice.getAvailableCredit()).isEqualByComparingTo("500");
            return;
        }

        var cardInvoice = (CardInvoice) sourceInvoice;
        assertThat(cardInvoice.getBalance()).isEqualByComparingTo("700");
        assertThat(cardInvoice.getSpendingLimit())
                .isEqualByComparingTo(transfer ? "700" : "1000");
    }

    private void assertDestinationInvoice(Invoice destinationInvoice) {
        assertThat(destinationInvoice.getOperation().getTransactionId()).isEqualTo("transaction-1");
        assertThat(destinationInvoice.getOperation().getInvoiceId()).isEqualTo("b");
        if (destinationInvoice instanceof CreditInvoice creditInvoice) {
            assertThat(creditInvoice.getUsedAmount()).isEqualByComparingTo("0");
            assertThat(creditInvoice.getAvailableCredit()).isEqualByComparingTo("1000");
            assertThat(creditInvoice.getBalance()).isEqualByComparingTo("100");
            return;
        }

        assertThat(destinationInvoice.getBalance()).isEqualByComparingTo("1300");
    }

    private void configureInvalidTransaction(
            String reason,
            CreditInvoice sourceInvoice,
            Invoice destinationInvoice,
            TransactionMessage message
    ) {
        switch (reason) {
            case "limit" -> message.setAmount(new BigDecimal("801"));
            case "owner" -> message.setUserId("other");
            case "currency" -> destinationInvoice.setCurrency("USD");
            case "frozen" -> destinationInvoice.setStatus(InvoiceStatus.FREEZE);
            case "deleted" -> sourceInvoice.setDeleted(true);
            case "negative" -> message.setAmount(BigDecimal.ZERO);
            case "same" -> message.setDestinationInvoiceId("a");
            case "cash" -> sourceInvoice.setCreditType(CreditType.CASH);
            case "inconsistent" -> sourceInvoice.setCreditLimit(new BigDecimal("999"));
            default -> throw new IllegalArgumentException("Unknown rejection reason: " + reason);
        }
    }
}
