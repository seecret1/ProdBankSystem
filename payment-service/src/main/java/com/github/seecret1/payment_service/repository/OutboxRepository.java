package com.github.seecret1.payment_service.repository;

import com.github.seecret1.payment_service.entity.PaymentOutbox;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxRepository extends JpaRepository<PaymentOutbox, String> {
}
