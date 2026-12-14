package com.github.seecret1.notification_service.repository;

import com.github.seecret1.notification_service.entity.enums.OutboxStatus;
import com.github.seecret1.notification_service.entity.DeliveryOutbox;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryOutboxRepository extends JpaRepository<DeliveryOutbox, String> {

    List<DeliveryOutbox> findByStatusOrderByCreatedAtAsc(OutboxStatus status, Pageable pageable);
}
