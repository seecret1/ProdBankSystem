package com.github.seecret1.order_service.repository;

import com.github.seecret1.order_service.entity.OrderCard;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface OrderCardRepository extends JpaRepository<OrderCard, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrderCard o where o.id = :id and o.deleted = false")
    Optional<OrderCard> findByIdForUpdate(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrderCard o where o.cardId = :cardId and o.deleted = false")
    Optional<OrderCard> findByCardIdForUpdate(String cardId);

    OrderCard findByTraceId(String traceId);

    Optional<OrderCard> findByCardId(String traceId);
}
