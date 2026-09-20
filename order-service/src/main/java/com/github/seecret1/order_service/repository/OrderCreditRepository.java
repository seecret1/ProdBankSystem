package com.github.seecret1.order_service.repository;

import com.github.seecret1.order_service.entity.OrderCredit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderCreditRepository extends JpaRepository<OrderCredit, String> {
}
