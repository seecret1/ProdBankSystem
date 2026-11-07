package com.github.seecret1.invoice_service.service;

import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.invoice_service.dto.request.CreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.CreditInvoiceResponse;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.enums.CreditType;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceAlreadyDeletedException;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceAlreadyExistsException;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceNotFoundException;
import com.github.seecret1.invoice_service.mapper.CreditInvoiceMapper;
import com.github.seecret1.invoice_service.mapper.OperationMapper;
import com.github.seecret1.invoice_service.repository.CreditInvoiceRepository;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.service.impl.CreditInvoiceServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditInvoiceServiceImplTest {

    @Mock private CreditInvoiceRepository repository;
    @Mock private InvoiceRepository invoiceRepository;
    @Mock private CreditInvoiceMapper mapper;
    @Mock private OperationMapper operationMapper;
    @InjectMocks private CreditInvoiceServiceImpl service;

    private static CreditInvoice invoice() {
        return CreditInvoice.builder().id("invoice-1").creditId("credit-1").creditType(CreditType.CARD)
                .invoiceType(InvoiceType.CREDIT).userId("user-1").invoiceNumber("number-1")
                .currency("RUB").status(InvoiceStatus.ACTIVE).balance(BigDecimal.ZERO)
                .creditLimit(new BigDecimal("1000.00"))
                .availableCredit(new BigDecimal("1000.00"))
                .usedAmount(BigDecimal.ZERO).deleted(false).build();
    }

    @Test
    void mapperInitializesCreditAndReturnsCardFields() {
        var request = new CreditInvoiceCreateRequest(
                "credit-1", CreditType.CARD, "user-1", "number-1", "RUB", new BigDecimal("1000.00"));
        CreditInvoiceMapper realMapper = new CreditInvoiceMapper();

        CreditInvoice entity = realMapper.toEntity(request);
        CreditInvoiceResponse response = realMapper.toResponse(entity);

        assertThat(entity.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(entity.getAvailableCredit()).isEqualByComparingTo(request.creditLimit());
        assertThat(entity.getUsedAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(entity.getDeleted()).isFalse();
        assertThat(response.cardId()).isEqualTo("credit-1");
        assertThat(response.creditId()).isEqualTo("credit-1");
        assertThat(response.creditType()).isEqualTo(CreditType.CARD);
        assertThat(entity.getInvoiceType()).isEqualTo(InvoiceType.CREDIT);
    }

    @Test
    void createsCreditInvoiceWithInitialBalances() {
        var request = new CreditInvoiceCreateRequest(
                "credit-1", CreditType.CARD, "user-1", "number-1", "RUB", new BigDecimal("1000.00"));
        CreditInvoice entity = invoice();
        when(mapper.toEntity(request)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);

        service.create(request);

        verify(invoiceRepository).existsByInvoiceNumber("number-1");
        verify(repository).existsByCreditId("credit-1");
        verify(repository).save(entity);
    }

    @Test
    void rejectsDuplicateCreditId() {
        var request = new CreditInvoiceCreateRequest(
                "credit-1", CreditType.CARD, "user-1", "number-1", "RUB", BigDecimal.TEN);
        when(repository.existsByCreditId("credit-1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(InvoiceAlreadyExistsException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void findsOnlyActiveCreditInvoices() {
        CreditInvoice entity = invoice();
        when(repository.findByIdNotDeleted("invoice-1")).thenReturn(Optional.of(entity));
        when(repository.findByCreditIdNotDeleted("card-1")).thenReturn(Optional.of(entity));
        when(repository.findByUserIdNotDeleted("user-1")).thenReturn(List.of(entity));
        when(mapper.toResponseList(List.of(entity))).thenReturn(List.of());

        service.findById("invoice-1");
        service.findByCardId("card-1");
        assertThat(service.findByUserId("user-1")).isEmpty();
        verify(mapper, times(2)).toResponse(entity);
    }

    @Test
    void paginatesNonDeletedInvoices() {
        PageModel model = mock(PageModel.class);
        var pageable = org.springframework.data.domain.PageRequest.of(0, 10);
        when(model.toPageRequest()).thenReturn(pageable);
        when(repository.findAllNotDeleted(pageable)).thenReturn(new PageImpl<>(List.of(invoice())));
        when(mapper.toResponseList(any())).thenReturn(List.of());

        var result = service.findAll(model);

        assertThat(result).isNotNull();
        verify(repository).findAllNotDeleted(pageable);
    }

    @Test
    void softDeleteRecordsAuthorAndRejectsRepeat() {
        CreditInvoice entity = invoice();
        when(repository.findById("invoice-1")).thenReturn(Optional.of(entity));

        service.softDelete("invoice-1", "admin");

        assertThat(entity.getDeleted()).isTrue();
        assertThat(entity.getDeletedBy()).isEqualTo("admin");
        assertThat(entity.getDeletedAt()).isNotNull();
        verify(repository).save(entity);
        assertThatThrownBy(() -> service.softDelete("invoice-1", "admin"))
                .isInstanceOf(InvoiceAlreadyDeletedException.class);
    }

    @Test
    void hardDeleteAlsoRemovesSoftDeletedInvoice() {
        CreditInvoice entity = invoice();
        entity.setDeleted(true);
        when(repository.findById("invoice-1")).thenReturn(Optional.of(entity));

        service.hardDelete("invoice-1");

        verify(repository).delete(entity);
    }

    @Test
    void missingInvoiceIsReported() {
        assertThatThrownBy(() -> service.findById("missing"))
                .isInstanceOf(InvoiceNotFoundException.class);
    }
}
