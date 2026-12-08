package com.github.seecret1.payment_service.service;

import com.github.seecret1.payment_service.aop.PaymentSecurityContext;
import com.github.seecret1.payment_service.dto.payment.PaymentRequest;
import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.dto.transfer.CardTransferRequest;
import com.github.seecret1.payment_service.dto.transfer.InvoiceTransferRequest;
import com.github.seecret1.payment_service.dto.transfer.PhoneTransferRequest;
import com.github.seecret1.payment_service.entity.enums.PaymentType;
import com.github.seecret1.payment_service.service.impl.TransferServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceImplTest {

    @Mock private PaymentService paymentService;
    @Mock private RecipientDirectoryService recipientDirectoryService;
    @Mock private PaymentSecuritySettingsService securitySettingsService;

    private TransferServiceImpl transferService;

    @BeforeEach
    void setUp() {
        transferService = new TransferServiceImpl(
                securitySettingsService,
                new PaymentSecurityContext(),
                paymentService,
                recipientDirectoryService
        );
        when(paymentService.create(any(), any())).thenReturn(new PaymentResponse(
                "payment", "source", "destination", new BigDecimal("100.00"), PaymentType.TRANSFER, "RUB"
        ));
    }

    @Test
    void createsInvoiceTransferWithCanonicalPaymentType() {
        transferService.createByInvoice("user", new InvoiceTransferRequest(
                "source", "destination", new BigDecimal("100.00"), "RUB"
        ));

        PaymentRequest request = capturePaymentRequest();
        assertThat(request.destinationInvoiceId()).isEqualTo("destination");
        assertThat(request.type()).isEqualTo(PaymentType.TRANSFER);
    }

    @Test
    void createsTransferWithoutConfirmationWhenSecuritySettingsAreMissing() {
        when(securitySettingsService.requiresConfirmation("user", new BigDecimal("100.00")))
                .thenReturn(false);

        PaymentResponse response = transferService.createByInvoice("user", new InvoiceTransferRequest(
                "source", "destination", new BigDecimal("100.00"), "RUB"
        ));

        assertThat(response.confirmationRequired()).isFalse();
        verify(paymentService).create(any(), any());
        verify(recipientDirectoryService, never()).resolveInvoiceIdByCard(any());
    }

    @Test
    void resolvesCardBeforeCreatingTransfer() {
        when(recipientDirectoryService.resolveInvoiceIdByCard("2200000000000004"))
                .thenReturn("card-invoice");

        transferService.createByCard("user", new CardTransferRequest(
                "source", "2200000000000004", new BigDecimal("100.00"), "RUB"
        ));

        assertThat(capturePaymentRequest().destinationInvoiceId()).isEqualTo("card-invoice");
    }

    @Test
    void resolvesPhoneBeforeCreatingTransfer() {
        when(recipientDirectoryService.resolveInvoiceId("+79991234567", "RUB"))
                .thenReturn("phone-invoice");

        transferService.createByPhone("user", new PhoneTransferRequest(
                "source", "+79991234567", new BigDecimal("100.00"), "RUB"
        ));

        assertThat(capturePaymentRequest().destinationInvoiceId()).isEqualTo("phone-invoice");
    }

    private PaymentRequest capturePaymentRequest() {
        var captor = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentService).create(org.mockito.ArgumentMatchers.eq("user"), captor.capture());
        return captor.getValue();
    }
}
