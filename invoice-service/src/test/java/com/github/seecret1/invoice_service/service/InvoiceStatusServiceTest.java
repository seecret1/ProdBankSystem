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
    private final InvoiceActionRepository actions = mock(InvoiceActionRepository.class);
    private final InvoiceStatusService service = new InvoiceStatusService(cards, credits, new InvoiceMapper(), actions);

    @ParameterizedTest
    @CsvSource({"DEBIT,BLOCKED", "DEBIT,FREEZE", "DEBIT_PERSONAL,BLOCKED", "DEBIT_PERSONAL,FREEZE",
            "CREDIT,BLOCKED", "CREDIT,FREEZE"})
    void restrictsEveryAccountTypeAndAcceptsRepeatedRequests(InvoiceType type, InvoiceStatus status) {
        var invoice = account(type);
        assertThat(service.restrict("invoice", type, status, "owner", false).status()).isEqualTo(status);
        assertThat(service.restrict("invoice", type, status, "owner", false).status()).isEqualTo(status);
        assertThat(invoice.getStatus()).isEqualTo(status);
        verify(actions, times(1)).save(argThat(action -> action.getInvoiceId().equals("invoice")
                && action.getUserId().equals("owner") && action.getAction().equals(status.name())
                && action.getPreviousStatus().equals("ACTIVE") && action.getCreatedAt() != null));
    }

    @Test void rejectsForeignOwnerAndAllowsAdmin() {
        var invoice = account(InvoiceType.DEBIT);
        assertThatThrownBy(() -> service.restrict("invoice", InvoiceType.DEBIT, InvoiceStatus.BLOCKED, "other", false))
                .hasMessageContaining("403");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ACTIVE);
        verifyNoInteractions(actions);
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

    @ParameterizedTest
    @CsvSource({"DEBIT,BLOCKED", "DEBIT,FREEZE", "DEBIT_PERSONAL,BLOCKED", "DEBIT_PERSONAL,FREEZE",
            "CREDIT,BLOCKED", "CREDIT,FREEZE"})
    void restoresEveryAccountTypeAndAcceptsRepeatedRequests(InvoiceType type, InvoiceStatus restrictedStatus) {
        var invoice = account(type);
        invoice.setStatus(restrictedStatus);

        assertThat(service.restore("invoice", type, restrictedStatus, "owner", false).status())
                .isEqualTo(InvoiceStatus.ACTIVE);
        assertThat(service.restore("invoice", type, restrictedStatus, "owner", false).status())
                .isEqualTo(InvoiceStatus.ACTIVE);

        String expectedAction = restrictedStatus == InvoiceStatus.BLOCKED ? "UNBLOCK" : "UNFREEZE";
        verify(actions, times(1)).save(argThat(action -> action.getInvoiceId().equals("invoice")
                && action.getAction().equals(expectedAction)
                && action.getPreviousStatus().equals(restrictedStatus.name())));
    }

    @Test void requiresMatchingStatusForRestore() {
        var blocked = account(InvoiceType.CREDIT);
        blocked.setStatus(InvoiceStatus.BLOCKED);
        assertThatThrownBy(() -> service.restore(
                "invoice", InvoiceType.CREDIT, InvoiceStatus.FREEZE, "owner", false))
                .hasMessageContaining("409");
        assertThat(blocked.getStatus()).isEqualTo(InvoiceStatus.BLOCKED);
        verifyNoInteractions(actions);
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
