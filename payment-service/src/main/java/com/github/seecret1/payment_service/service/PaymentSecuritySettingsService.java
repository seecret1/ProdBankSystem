package com.github.seecret1.payment_service.service;

import com.github.seecret1.payment_service.dto.security.*;
import com.github.seecret1.payment_service.entity.PaymentSecuritySettings;
import com.github.seecret1.payment_service.repository.PaymentSecuritySettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class PaymentSecuritySettingsService {

    private final PaymentSecuritySettingsRepository repository;

    @Transactional(readOnly = true)
    @Cacheable(value = "paymentSecurityByUser", key = "#userId")
    public PaymentSecuritySettingsResponse findByUserId(String userId) {
        return repository.findByUserId(userId)
                .map(this::toResponse)
                .orElseGet(() -> new PaymentSecuritySettingsResponse(false, null));
    }

    @Transactional
    @CachePut(value = "paymentSecurityByUser", key = "#userId")
    public PaymentSecuritySettingsResponse update(String userId, PaymentSecuritySettingsRequest request) {
        PaymentSecuritySettings settings = repository.findByUserId(userId)
                .orElseGet(() -> PaymentSecuritySettings.builder().userId(userId).build());

        settings.setTransferConfirmationEnabled(request.transferConfirmationEnabled());
        settings.setConfirmationThreshold(request.confirmationThreshold());
        settings.setUpdatedAt(Instant.now());
        return toResponse(repository.save(settings));
    }

    public boolean requiresConfirmation(String userId, java.math.BigDecimal amount) {
        return repository.findByUserId(userId)
                .filter(PaymentSecuritySettings::isTransferConfirmationEnabled)
                .filter(settings -> settings.getConfirmationThreshold() == null
                        || amount.compareTo(settings.getConfirmationThreshold()) >= 0)
                .isPresent();
    }

    private PaymentSecuritySettingsResponse toResponse(PaymentSecuritySettings settings) {
        return new PaymentSecuritySettingsResponse(
                settings.isTransferConfirmationEnabled(),
                settings.getConfirmationThreshold()
        );
    }
}
