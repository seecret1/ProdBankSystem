package com.github.seecret1.payment_service.repository;

import com.github.seecret1.payment_service.entity.PaymentSecuritySettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentSecuritySettingsRepository extends JpaRepository<PaymentSecuritySettings, String> {
    Optional<PaymentSecuritySettings> findByUserId(String userId);
}
