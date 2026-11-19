package com.github.seecret1.payment_service.repository;

import com.github.seecret1.payment_service.entity.RecipientInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecipientInvoiceRepository extends JpaRepository<RecipientInvoice, String> {

    Optional<RecipientInvoice> findByUserIdAndCurrencyAndActiveTrue(String userId, String currency);
}
