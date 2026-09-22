package com.github.seecret1.order_service.repository;

import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.OrderCredit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderCreditRepository extends JpaRepository<OrderCredit, String> {

    @Query("""
        SELECT oc FROM OrderCard oc WHERE oc.traceId = :traceId
    """)
    OrderCredit findByTraceId(String traceId);
}
