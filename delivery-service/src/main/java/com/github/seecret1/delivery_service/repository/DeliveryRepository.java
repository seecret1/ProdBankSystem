package com.github.seecret1.delivery_service.repository;

import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Set;

public interface DeliveryRepository extends JpaRepository<CardDelivery, String> {
    Optional<CardDelivery> findByTraceId(String traceId);

    Optional<CardDelivery> findFirstByOrderIdAndDeletedFalse(String orderId);

    boolean existsByOrderIdAndRecipientUserIdAndDeletedFalse(String orderId, String userId);

    boolean existsByRecipientUserIdAndStatusNotInAndDeletedFalse(
            String userId,
            Set<DeliveryStatus> terminalStatuses
    );

    boolean existsByIdAndCourierUserId(String id, String userId);

    @EntityGraph(attributePaths = {
            "recipient", "courier",
            "originAddress", "originAddress.country",
            "destinationAddress", "destinationAddress.country"
    })
    @Query("""
            SELECT d FROM CardDelivery d
            WHERE d.deleted = false
              AND (:userId IS NULL OR d.recipient.userId = :userId)
              AND (:orderId IS NULL OR d.orderId = :orderId)
              AND (:status IS NULL OR d.status = :status)
              ORDER BY d.createdAt DESC, d.id DESC
            """)
    Page<CardDelivery> findForAdmin(
            @Param("userId") String userId,
            @Param("orderId") String orderId,
            @Param("status") DeliveryStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "recipient", "courier",
            "originAddress", "originAddress.country",
            "destinationAddress", "destinationAddress.country"
    })
    Optional<CardDelivery> findByIdAndDeletedFalse(String id);

    @EntityGraph(attributePaths = {
            "recipient", "courier",
            "originAddress", "originAddress.country",
            "destinationAddress", "destinationAddress.country"
    })
    Optional<CardDelivery> findFirstByRecipientUserIdAndDeletedFalseOrderByCreatedAtDescIdDesc(String userId);
}
