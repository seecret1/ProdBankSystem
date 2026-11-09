package com.github.seecret1.payment_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.payment_service.aop.PaymentSecurityAspect;
import com.github.seecret1.payment_service.aop.PaymentSecurityContext;
import com.github.seecret1.payment_service.aop.SecurePaymentCreation;
import com.github.seecret1.payment_service.client.CardSecurityClient;
import com.github.seecret1.payment_service.controller.PaymentController;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import com.github.seecret1.payment_service.dto.card.ConsumedCardAuthorizationResponse;
import com.github.seecret1.payment_service.dto.payment.*;
import com.github.seecret1.payment_service.entity.Payment;
import com.github.seecret1.payment_service.entity.enums.*;
import com.github.seecret1.payment_service.mapper.PaymentManualMapper;
import com.github.seecret1.payment_service.repository.*;
import com.github.seecret1.payment_service.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentSecurityFlowTest {

    @Mock PaymentRepository paymentRepository;
    @Mock PaymentJdbcRepository paymentJdbcRepository;
    @Mock OutboxService outboxService;
    @Mock CardSecurityClient cardSecurityClient;
    @Mock PaymentSecuritySettingsService settingsService;

    private PaymentService service;
    private PaymentSecurityAspect securityAspect;

    @BeforeEach
    void setUp() {
        PaymentSecurityContext context = new PaymentSecurityContext();
        service = new PaymentServiceImpl(
                paymentRepository,
                paymentJdbcRepository,
                outboxService,
                new PaymentManualMapper(),
                new ObjectMapper(),
                context
        );
        securityAspect = new PaymentSecurityAspect(cardSecurityClient, settingsService, context);
        lenient().when(paymentRepository.save(any())).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            if (payment.getId() == null) payment.setId("payment-1");
            return payment;
        });
    }

    @Test
    void transferIsNotPublishedUntilConfirmed() throws Throwable {
        when(settingsService.requiresConfirmation("user-1", new BigDecimal("100.00"))).thenReturn(true);
        PaymentRequest request = new PaymentRequest(
                "source", "destination", new BigDecimal("100.00"), PaymentType.TRANSFER, "RUB");

        PaymentResponse created = secureCreate(request);

        assertThat(created.status()).isEqualTo(PaymentStatus.AWAITING_CONFIRMATION);
        assertThat(created.confirmationToken()).isNotBlank();
        verify(outboxService, never()).saveOutbox(any(), any());

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        Payment stored = captor.getValue();
        when(paymentRepository.findByIdForUpdate("payment-1")).thenReturn(Optional.of(stored));

        PaymentResponse confirmed = service.confirm("user-1", "payment-1", created.confirmationToken());

        assertThat(confirmed.status()).isEqualTo(PaymentStatus.CREATED);
        verify(outboxService).saveOutbox(eq(stored), any());
    }

    @Test
    void physicalPaymentConsumesCardAuthorization() throws Throwable {
        when(cardSecurityClient.consume(any())).thenReturn(
                new ConsumedCardAuthorizationResponse("card-1", "source"));
        PaymentRequest request = new PaymentRequest(
                "source", "merchant", new BigDecimal("25.00"), PaymentType.CARD_PAYMENT, "RUB", "card-token");

        PaymentResponse response = secureCreate(request);

        assertThat(response.status()).isEqualTo(PaymentStatus.CREATED);
        verify(cardSecurityClient).consume(any());
        verify(outboxService).saveOutbox(any(), any());
    }

    @Test
    void controllerProxyRejectsPhysicalPaymentWithoutCardAuthorization() {
        PaymentController controller = new PaymentController(service);
        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(controller);
        proxyFactory.addAspect(securityAspect);
        PaymentController proxy = proxyFactory.getProxy();
        PaymentRequest request = new PaymentRequest(
                "source", "merchant", new BigDecimal("25.00"), PaymentType.CARD_PAYMENT, "RUB");

        assertThatThrownBy(() -> proxy.createPayment(principal(), request))
                .isInstanceOf(com.github.seecret1.payment_service.exception.PaymentSecurityException.class)
                .hasMessage("Card authorization is required for physical operations");

        verifyNoInteractions(paymentRepository, outboxService, cardSecurityClient);
    }

    private PaymentResponse secureCreate(PaymentRequest request) throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.proceed()).thenAnswer(invocation -> service.create("user-1", request));
        SecurePaymentCreation annotation = PaymentController.class
                .getMethod("createPayment", UserPrincipal.class, PaymentRequest.class)
                .getAnnotation(SecurePaymentCreation.class);
        assertThat(annotation).isNotNull();
        return (PaymentResponse) securityAspect.secure(joinPoint, annotation, principal(), request);
    }

    private UserPrincipal principal() {
        return new UserPrincipal(
                "user@example.com", "password", List.of(), "user-1", "user@example.com", "ROLE_USER");
    }
}
