package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.entity.*;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import com.github.seecret1.invoice_service.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoiceStatusServiceTest {
    private final CardInvoiceRepository cards = mock(CardInvoiceRepository.class);
    private final CreditInvoiceRepository credits = mock(CreditInvoiceRepository.class);
    private final InvoiceStatusService service = new InvoiceStatusService(cards, credits, new InvoiceMapper());

    @ParameterizedTest
    @CsvSource({"DEBIT,BLOCKED", "DEBIT,FREEZE", "DEBIT_PERSONAL,BLOCKED", "DEBIT_PERSONAL,FREEZE",
            "CREDIT,BLOCKED", "CREDIT,FREEZE"})
    void restrictsEveryAccountTypeAndAcceptsRepeatedRequests(InvoiceType type, InvoiceStatus status) {
        var invoice = account(type);
        assertThat(service.restrict("invoice", type, status, "owner", false).status()).isEqualTo(status);
        assertThat(service.restrict("invoice", type, status, "owner", false).status()).isEqualTo(status);
        assertThat(invoice.getStatus()).isEqualTo(status);
    }

    @Test void rejectsForeignOwnerAndAllowsAdmin() {
        var invoice = account(InvoiceType.DEBIT);
        assertThatThrownBy(() -> service.restrict("invoice", InvoiceType.DEBIT, InvoiceStatus.BLOCKED, "other", false))
                .hasMessageContaining("403");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ACTIVE);
        service.restrict("invoice", InvoiceType.DEBIT, InvoiceStatus.BLOCKED, "admin", true);
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.BLOCKED);
    }

    @Test void cannotFreezeBlockedAccountOrChangeDeletedAccount() {
        var invoice = account(InvoiceType.CREDIT);
        invoice.setStatus(InvoiceStatus.BLOCKED);
        assertThatThrownBy(() -> service.restrict("invoice", InvoiceType.CREDIT, InvoiceStatus.FREEZE, "owner", false))
                .hasMessageContaining("409");
        invoice.setDeleted(true);
        assertThatThrownBy(() -> service.restrict("invoice", InvoiceType.CREDIT, InvoiceStatus.BLOCKED, "owner", false))
                .hasMessageContaining("410");
    }

    @Test void rejectsMissingAccountAndUnsupportedStatus() {
        assertThatThrownBy(() -> service.restrict("missing", InvoiceType.DEBIT, InvoiceStatus.BLOCKED, "owner", false))
                .hasMessageContaining("404");
        assertThatThrownBy(() -> service.restrict("invoice", InvoiceType.DEBIT, InvoiceStatus.ACTIVE, "owner", false))
                .hasMessageContaining("400");
    }

    private BaseInvoiceEntity account(InvoiceType type) {
        if (type == InvoiceType.CREDIT) {
            var invoice = CreditInvoice.builder().id("invoice").userId("owner").creditId("loan")
                    .creditType(CreditType.CASH).status(InvoiceStatus.ACTIVE).deleted(false).build();
            when(credits.findByIdWithLock("invoice")).thenReturn(Optional.of(invoice));
            return invoice;
        }
        var invoice = CardInvoice.builder().id("invoice").userId("owner").cardId("card")
                .invoiceType(type).status(InvoiceStatus.ACTIVE).deleted(false).build();
        when(cards.findByIdWithLock("invoice")).thenReturn(Optional.of(invoice));
        return invoice;
    }
}
