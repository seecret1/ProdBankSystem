package com.github.seecret1.notification_service.repository;

import com.github.seecret1.notification_service.entity.EmailDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailDeliveryRepository extends JpaRepository<EmailDelivery, String> {
}
