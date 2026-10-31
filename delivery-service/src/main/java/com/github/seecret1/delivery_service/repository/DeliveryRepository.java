package com.github.seecret1.delivery_service.repository;

import com.github.seecret1.delivery_service.entity.CardDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<CardDelivery, String> {
    Optional<CardDelivery> findByTraceId(String traceId);

    Optional<CardDelivery> findFirstByOrderIdAndDeletedFalse(String orderId);

    boolean existsByOrderIdAndRecipientUserIdAndDeletedFalse(String orderId, String userId);

    boolean existsByRecipientUserId(String userId);

    boolean existsByIdAndCourierUserId(String id, String userId);
}
