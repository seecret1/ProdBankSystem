package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.AbstractIntegrationTest;
import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.dto.transaction.TransactionDto;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.repository.CardInvoiceRepository;
import com.github.seecret1.invoice_service.repository.OperationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TransactionService Integration Tests (H2)")
class TransactionServiceIT extends AbstractIntegrationTest {

    @Autowired private TransactionService transactionService;
    @Autowired private CardInvoiceRepository invoiceRepository;
    @Autowired private OperationRepository operationRepository;
    @Autowired private com.github.seecret1.invoice_service.repository.InvoiceRepository allInvoices;
    @Autowired private jakarta.persistence.EntityManager entityManager;
    @Autowired private org.springframework.transaction.PlatformTransactionManager transactionManager;

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value = PaymentType.class, names = {"TRANSFER", "CARD_PAYMENT"})
    void spendsCreditAndPersistsDebt(PaymentType type) {
        var credit = allInvoices.save(com.github.seecret1.invoice_service.entity.CreditInvoice.builder()
                .creditId(UUID.randomUUID().toString()).creditType(CreditType.CARD)
                .invoiceType(InvoiceType.CREDIT).invoiceNumber(UUID.randomUUID().toString())
                .userId("user-src").currency("RUB").status(InvoiceStatus.ACTIVE).deleted(false)
                .balance(new BigDecimal("50")).creditLimit(new BigDecimal("1000"))
                .availableCredit(new BigDecimal("1000")).usedAmount(BigDecimal.ZERO).build());
        var message = TransactionMessage.builder().traceId(UUID.randomUUID().toString())
                .userId("user-src").sourceInvoiceId(credit.getId()).destinationInvoiceId(dest.getId())
                .amount(new BigDecimal("300")).currency("RUB").paymentType(type).build();
        PaymentStatus expectedStatus = type == PaymentType.TRANSFER ? PaymentStatus.COMPLETED : PaymentStatus.PROCESSING;
        assertThat(transactionService.transactionProcessing(message).getStatus()).isEqualTo(expectedStatus);
        entityManager.flush();
        entityManager.clear();
        var stored = (com.github.seecret1.invoice_service.entity.CreditInvoice) allInvoices.findById(credit.getId()).orElseThrow();
        assertThat(stored.getBalance()).isEqualByComparingTo("0");
        assertThat(stored.getUsedAmount()).isEqualByComparingTo("250");
        assertThat(stored.getAvailableCredit()).isEqualByComparingTo("750");
        assertThat(allInvoices.findById(dest.getId()).orElseThrow().getBalance()).isEqualByComparingTo("5300");
        assertThat(stored.getOperation().getCommissionAmount()).isEqualByComparingTo("0");
    }

    @Test void rejectedCreditPaymentDoesNotMarkTransactionRollbackOnly() {
        var message = TransactionMessage.builder().userId("user-src").sourceInvoiceId(source.getId())
                .destinationInvoiceId(dest.getId()).amount(new BigDecimal("10001"))
                .currency("RUB").paymentType(PaymentType.CARD_PAYMENT).build();
        new org.springframework.transaction.support.TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            assertThat(transactionService.transactionProcessing(message).getStatus()).isEqualTo(PaymentStatus.REJECTED);
            assertThat(status.isRollbackOnly()).isFalse();
        });
        entityManager.flush();
        assertThat(source.getBalance()).isEqualByComparingTo("10000");
    }

    private CardInvoice source;
    private CardInvoice dest;

    @BeforeEach
    void setUp() {
        source = invoiceRepository.save(CardInvoice.builder().cardId("src-card-" + UUID.randomUUID()).invoiceType(InvoiceType.DEBIT).invoiceNumber("INV-SRC-" + UUID.randomUUID()).userId("user-src").currency("RUB").status(InvoiceStatus.ACTIVE).balance(new BigDecimal("10000.00")).spendingLimit(new BigDecimal("5000.00")).freeLimit(new BigDecimal("1000.00")).deleted(false).build());
        dest = invoiceRepository.save(CardInvoice.builder().cardId("dst-card-" + UUID.randomUUID()).invoiceType(InvoiceType.DEBIT).invoiceNumber("INV-DST-" + UUID.randomUUID()).userId("user-dst").currency("RUB").status(InvoiceStatus.ACTIVE).balance(new BigDecimal("5000.00")).spendingLimit(new BigDecimal("5000.00")).freeLimit(new BigDecimal("1000.00")).deleted(false).build());
        entityManager.flush();
    }

    @Test @DisplayName("transactionProcessing: should complete successfully and update balances")
    void shouldCompleteSuccessfully() {
        TransactionDto dto = new TransactionDto("user-src", "pay-1", source.getId(), dest.getId(), new BigDecimal("500.00"), "RUB", TransactionType.DEBIT, TransactionStatus.PENDING);
        TransactionMessage msg = TransactionMessage.builder().traceId(UUID.randomUUID().toString()).userId("user-src").sourceInvoiceId(source.getId()).destinationInvoiceId(dest.getId()).amount(new BigDecimal("500.00")).currency("RUB").paymentType(PaymentType.CARD_PAYMENT).status(PaymentStatus.PROCESSING).data(dto).build();

        TransactionMessage result = transactionService.transactionProcessing(msg);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.PROCESSING);
        CardInvoice updatedSource = invoiceRepository.findById(source.getId()).orElseThrow();
        CardInvoice updatedDest = invoiceRepository.findById(dest.getId()).orElseThrow();
        assertThat(updatedSource.getBalance()).isEqualByComparingTo("9500.00");
        assertThat(updatedDest.getBalance()).isEqualByComparingTo("5500.00");
        assertThat(operationRepository.findAll())
                .hasSizeGreaterThanOrEqualTo(2)
                .allSatisfy(operation -> {
                    assertThat(operation.getCommissionPercent()).isEqualByComparingTo(BigDecimal.ZERO);
                    assertThat(operation.getCommissionAmount()).isEqualByComparingTo(BigDecimal.ZERO);
                });
    }

    @Test @DisplayName("transactionProcessing: should fail on insufficient balance")
    void shouldFailInsufficientBalance() {
        source.setBalance(new BigDecimal("10.00"));
        invoiceRepository.save(source);
        TransactionDto dto = new TransactionDto("user-src", "pay-2", source.getId(), dest.getId(), new BigDecimal("500.00"), "RUB", TransactionType.DEBIT, TransactionStatus.PENDING);
        TransactionMessage msg = TransactionMessage.builder().traceId(UUID.randomUUID().toString()).userId("user-src").sourceInvoiceId(source.getId()).destinationInvoiceId(dest.getId()).amount(new BigDecimal("500.00")).currency("RUB").paymentType(PaymentType.CARD_PAYMENT).data(dto).build();

        TransactionMessage result = transactionService.transactionProcessing(msg);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.REJECTED);
        // balances unchanged
        assertThat(invoiceRepository.findById(source.getId()).orElseThrow().getBalance()).isEqualByComparingTo("10.00");
    }

    @Test @DisplayName("transactionProcessing: should fail on currency mismatch")
    void shouldFailCurrencyMismatch() {
        dest.setCurrency("USD");
        invoiceRepository.save(dest);
        TransactionDto dto = new TransactionDto("user-src", "pay-3", source.getId(), dest.getId(), new BigDecimal("100.00"), "RUB", TransactionType.CREDIT, TransactionStatus.PENDING);
        TransactionMessage msg = TransactionMessage.builder().traceId(UUID.randomUUID().toString()).userId("user-src").sourceInvoiceId(source.getId()).destinationInvoiceId(dest.getId()).amount(new BigDecimal("100.00")).currency("RUB").paymentType(PaymentType.TRANSFER).data(dto).build();

        TransactionMessage result = transactionService.transactionProcessing(msg);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.REJECTED);
    }

    @Test @DisplayName("transactionProcessing: should handle blocked invoice")
    void shouldFailBlocked() {
        source.setStatus(InvoiceStatus.BLOCKED);
        invoiceRepository.save(source);
        TransactionDto dto = new TransactionDto("user-src", "pay-4", source.getId(), dest.getId(), new BigDecimal("100.00"), "RUB", TransactionType.DEBIT, TransactionStatus.PENDING);
        TransactionMessage msg = TransactionMessage.builder().traceId(UUID.randomUUID().toString()).userId("user-src").sourceInvoiceId(source.getId()).destinationInvoiceId(dest.getId()).amount(new BigDecimal("100.00")).currency("RUB").paymentType(PaymentType.CARD_PAYMENT).data(dto).build();

        TransactionMessage result = transactionService.transactionProcessing(msg);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.REJECTED);
    }
}
