package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.entity.*;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.mapper.*;
import com.github.seecret1.invoice_service.repository.*;
import com.github.seecret1.invoice_service.service.impl.InvoiceViewServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.data.domain.Page;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoiceViewServiceTest {
    final InvoiceRepository invoices = mock(InvoiceRepository.class);
    final InvoiceActionRepository actions = mock(InvoiceActionRepository.class);
    final InvoiceCardActionRepository cardActions = mock(InvoiceCardActionRepository.class);
    final OperationRepository operations = mock(OperationRepository.class);
    final InvoiceViewServiceImpl service = new InvoiceViewServiceImpl(invoices, new InvoiceMapper(), new OperationMapper(), actions, cardActions, operations);

    @BeforeEach void setup() {
        ReflectionTestUtils.setField(service, "pageSize", 20);
    }

    @Test void returnsOnlyOwnerAccountAndScopedHistory() {
        when(invoices.findByIdNotDeleted("invoice")).thenReturn(Optional.of(CardInvoice.builder()
                .id("invoice").userId("owner").invoiceType(InvoiceType.DEBIT).build()));
        when(actions.findByInvoiceIdAndUserId(eq("invoice"), eq("owner"), any())).thenReturn(Page.empty());
        when(cardActions.findByInvoiceIdAndUserId(eq("invoice"), eq("owner"), any())).thenReturn(Page.empty());
        when(operations.findInvoiceHistory(eq("invoice"), any())).thenReturn(Page.empty());
        assertThat(service.get("invoice", InvoiceType.DEBIT).id()).isEqualTo("invoice");
        assertThat(service.history("invoice", InvoiceType.DEBIT, 0).hasNext()).isFalse();
        verify(operations).findInvoiceHistory(eq("invoice"), any());
    }
    @Test void returnsCreditAccount() {
        when(invoices.findByIdNotDeleted("credit")).thenReturn(Optional.of(CreditInvoice.builder()
                .id("credit").userId("owner").invoiceType(InvoiceType.CREDIT).build()));
        assertThat(service.get("credit", InvoiceType.CREDIT).id()).isEqualTo("credit");
    }
    @Test void refusesWrongAccountType() {
        when(invoices.findByIdNotDeleted("invoice")).thenReturn(Optional.of(CardInvoice.builder().userId("owner").invoiceType(InvoiceType.DEBIT).build()));
        assertThatThrownBy(() -> service.history("invoice", InvoiceType.DEBIT_PERSONAL, 0)).hasMessageContaining("404");
        verifyNoInteractions(actions, cardActions, operations);
    }
}
