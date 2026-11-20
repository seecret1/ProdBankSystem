package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.request.CardInvoiceCreateRequest;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceAlreadyExistsException;
import com.github.seecret1.invoice_service.mapper.CardInvoiceMapper;
import com.github.seecret1.invoice_service.mapper.OperationMapper;
import com.github.seecret1.invoice_service.repository.CardInvoiceRepository;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.service.impl.CardInvoiceServiceImpl;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CardInvoiceOrderReplayTest {
    private final CardInvoiceRepository repository = mock(CardInvoiceRepository.class);
    private final InvoiceRepository invoiceRepository = mock(InvoiceRepository.class);
    private final CardInvoiceMapper mapper = new CardInvoiceMapper();
    private final CardInvoiceServiceImpl service = new CardInvoiceServiceImpl(
            mock(InvoiceEntityService.class), repository, invoiceRepository, mapper, mock(OperationMapper.class),
            mock(RecipientInvoiceEventService.class));
    private final CardInvoiceCreateRequest request = new CardInvoiceCreateRequest("card",
            InvoiceType.DEBIT_PERSONAL, "user", "new-number", "RUB", BigDecimal.ZERO,
            BigDecimal.TEN, BigDecimal.ONE);

    private CardInvoice existing() {
        var invoice = CardInvoice.builder().id("invoice").cardId("card").userId("user")
                .invoiceType(InvoiceType.DEBIT_PERSONAL).invoiceNumber("original-number")
                .currency("RUB").balance(BigDecimal.TEN).deleted(false).build();
        when(repository.findByCardId("card")).thenReturn(Optional.of(invoice));
        return invoice;
    }

    @Test void duplicateReturnsOriginalInvoiceWithoutResettingBalance() {
        var invoice = existing();
        var result = service.createForOrder(request);
        assertThat(result.id()).isEqualTo("invoice");
        assertThat(result.invoiceNumber()).isEqualTo("original-number");
        assertThat(invoice.getBalance()).isEqualTo(BigDecimal.TEN);
        verify(repository, never()).save(any());
    }

    @Test void newOrderCreatesInvoice() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        assertThat(service.createForOrder(request).cardId()).isEqualTo("card");
        verify(repository).save(any());
    }

    @Test void conflictingOwnerIsNotTreatedAsReplay() {
        existing().setUserId("someone-else");
        assertThatThrownBy(() -> service.createForOrder(request)).isInstanceOf(InvoiceAlreadyExistsException.class);
        verify(repository, never()).save(any());
    }

    @Test void deletedInvoiceIsNotReused() {
        existing().setDeleted(true);
        assertThatThrownBy(() -> service.createForOrder(request)).isInstanceOf(InvoiceAlreadyExistsException.class);
    }

    @Test void conflictingCurrencyIsNotReused() {
        existing().setCurrency("USD");
        assertThatThrownBy(() -> service.createForOrder(request)).isInstanceOf(InvoiceAlreadyExistsException.class);
    }

    @Test void conflictingTypeIsNotReused() {
        existing().setInvoiceType(InvoiceType.DEBIT);
        assertThatThrownBy(() -> service.createForOrder(request)).isInstanceOf(InvoiceAlreadyExistsException.class);
    }
}
