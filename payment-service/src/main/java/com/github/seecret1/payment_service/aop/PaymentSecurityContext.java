package com.github.seecret1.payment_service.aop;

import org.springframework.stereotype.Component;

@Component
public class PaymentSecurityContext {

    private final ThreadLocal<Boolean> transferConfirmationRequired = new ThreadLocal<>();

    public boolean isTransferConfirmationRequired() {
        return Boolean.TRUE.equals(transferConfirmationRequired.get());
    }

    public Object proceed(boolean confirmationRequired, ProceedingOperation operation) throws Throwable {
        transferConfirmationRequired.set(confirmationRequired);
        try {
            return operation.proceed();
        } finally {
            transferConfirmationRequired.remove();
        }
    }

    @FunctionalInterface
    public interface ProceedingOperation {
        Object proceed() throws Throwable;
    }
}
