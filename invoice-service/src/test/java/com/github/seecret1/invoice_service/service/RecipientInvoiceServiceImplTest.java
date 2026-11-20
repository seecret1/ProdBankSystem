package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.service.impl.RecipientInvoiceServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecipientInvoiceServiceImplTest {

    private final InvoiceRepository repository = mock(InvoiceRepository.class);
    private final RecipientInvoiceEventService eventService = mock(RecipientInvoiceEventService.class);
    private final RecipientInvoiceServiceImpl service = new RecipientInvoiceServiceImpl(repository, eventService);

    @Test
    void switchesPrimaryInvoice() {
        var oldPrimary = CardInvoice.builder()
                .id("old")
                .userId("user")
                .currency("RUB")
                .status(InvoiceStatus.ACTIVE)
                .primaryAccount(true)
                .deleted(false)
                .build();
        var invoice = CardInvoice.builder()
                .id("invoice")
                .userId("user")
                .currency("RUB")
                .status(InvoiceStatus.ACTIVE)
                .deleted(false)
                .build();
        when(repository.findByIdNotDeleted("invoice")).thenReturn(Optional.of(invoice));
        when(repository.findCardInvoicesForPrimaryUpdate("user", "RUB"))
                .thenReturn(List.of(oldPrimary, invoice));

        var result = service.setPrimary("invoice");

        assertThat(result.invoiceId()).isEqualTo("invoice");
        assertThat(oldPrimary.isPrimaryAccount()).isFalse();
        assertThat(invoice.isPrimaryAccount()).isTrue();
    }

    @Test
    void rejectsNonCardInvoiceAsPrimary() {
        var invoice = mock(com.github.seecret1.invoice_service.entity.Invoice.class);
        when(repository.findByIdNotDeleted("invoice")).thenReturn(Optional.of(invoice));

        assertThatThrownBy(() -> service.setPrimary("invoice"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
