package com.github.seecret1.payment_service.aop;

import com.github.seecret1.payment_service.client.CardSecurityClient;
import com.github.seecret1.payment_service.dto.card.ConsumeCardAuthorizationRequest;
import com.github.seecret1.payment_service.dto.payment.PaymentRequest;
import com.github.seecret1.payment_service.entity.enums.PaymentType;
import com.github.seecret1.payment_service.exception.PaymentSecurityException;
import com.github.seecret1.payment_service.service.PaymentSecuritySettingsService;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class PaymentSecurityAspect {

    private final CardSecurityClient cardSecurityClient;
    private final PaymentSecuritySettingsService settingsService;
    private final PaymentSecurityContext securityContext;

    @Around(
            value = "@annotation(securePaymentCreation) && args(principal, request)",
            argNames = "joinPoint,securePaymentCreation,principal,request"
    )
    public Object secure(
            ProceedingJoinPoint joinPoint,
            SecurePaymentCreation securePaymentCreation,
            UserPrincipal principal,
            PaymentRequest request
    ) throws Throwable {
        String userId = principal.getUserId();

        validateCardAuthorization(userId, request);
        boolean confirmationRequired = request.type() == PaymentType.TRANSFER && settingsService.requiresConfirmation(userId, request.amount());
        return securityContext.proceed(confirmationRequired, joinPoint::proceed);
    }

    private void validateCardAuthorization(String userId, PaymentRequest request) {
        if (!isPhysicalOperation(request.type())) {
            return;
        }
        if (request.cardAuthorizationToken() == null || request.cardAuthorizationToken().isBlank()) {
            throw new PaymentSecurityException("Card authorization is required for physical operations");
        }
        var authorization = cardSecurityClient.consume(
                new ConsumeCardAuthorizationRequest(
                        request.cardAuthorizationToken(),
                        userId,
                        request.type(),
                        request.amount(),
                        request.currency()
                )
        );
        String cardInvoiceId = authorization.invoiceId();
        boolean invoiceMatches = request.type() == PaymentType.DEPOSIT
                ? cardInvoiceId != null && cardInvoiceId.equals(request.destinationInvoiceId())
                : cardInvoiceId != null && cardInvoiceId.equals(request.sourceInvoiceId());
        if (!invoiceMatches) {
            throw new PaymentSecurityException("Authorized card does not match the payment invoice");
        }
    }

    private boolean isPhysicalOperation(PaymentType type) {
        return type == PaymentType.CARD_PAYMENT
                || type == PaymentType.WITHDRAWAL
                || type == PaymentType.DEPOSIT;
    }
}
