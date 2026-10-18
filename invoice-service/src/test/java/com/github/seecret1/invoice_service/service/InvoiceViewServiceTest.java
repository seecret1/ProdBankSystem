package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.entity.*;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.mapper.*;
import com.github.seecret1.invoice_service.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoiceViewServiceTest {
    final InvoiceRepository invoices = mock(InvoiceRepository.class);
    final InvoiceActionRepository actions = mock(InvoiceActionRepository.class);
    final InvoiceCardActionRepository cardActions = mock(InvoiceCardActionRepository.class);
    final OperationRepository operations = mock(OperationRepository.class);
    final InvoiceViewService service = new InvoiceViewService(invoices, new InvoiceMapper(), new OperationMapper(), actions, cardActions, operations);

    @Test void refusesForeignHistoryBeforeReadingAnyEvents() {
        when(invoices.findByIdNotDeleted("invoice")).thenReturn(Optional.of(CardInvoice.builder()
                .id("invoice").userId("owner").invoiceType(InvoiceType.DEBIT).build()));
        assertThatThrownBy(() -> service.history("invoice", InvoiceType.DEBIT, "other", 0)).hasMessageContaining("403");
        verifyNoInteractions(actions, cardActions, operations);
    }
    @Test void returnsOnlyOwnerAccountAndScopedHistory() {
        when(invoices.findByIdNotDeleted("invoice")).thenReturn(Optional.of(CardInvoice.builder()
                .id("invoice").userId("owner").invoiceType(InvoiceType.DEBIT).build()));
        when(actions.findByInvoiceIdAndUserId(eq("invoice"), eq("owner"), any())).thenReturn(Page.empty());
        when(cardActions.findByInvoiceIdAndUserId(eq("invoice"), eq("owner"), any())).thenReturn(Page.empty());
        when(operations.findInvoiceHistory(eq("invoice"), any())).thenReturn(Page.empty());
        assertThat(service.get("invoice", InvoiceType.DEBIT, "owner").id()).isEqualTo("invoice");
        assertThat(service.history("invoice", InvoiceType.DEBIT, "owner", 0).hasNext()).isFalse();
        verify(operations).findInvoiceHistory(eq("invoice"), any());
    }
    @Test void creditAccountAlsoChecksOwner() {
        when(invoices.findByIdNotDeleted("credit")).thenReturn(Optional.of(CreditInvoice.builder()
                .userId("owner").invoiceType(InvoiceType.CREDIT).build()));
        assertThatThrownBy(() -> service.get("credit", InvoiceType.CREDIT, "other")).hasMessageContaining("403");
    }
    @Test void refusesWrongAccountType() {
        when(invoices.findByIdNotDeleted("invoice")).thenReturn(Optional.of(CardInvoice.builder().userId("owner").invoiceType(InvoiceType.DEBIT).build()));
        assertThatThrownBy(() -> service.history("invoice", InvoiceType.DEBIT_PERSONAL, "owner", 0)).hasMessageContaining("404");
        verifyNoInteractions(actions, cardActions, operations);
    }
}
