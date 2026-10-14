package com.github.seecret1.order_service.repository;

import com.github.seecret1.order_service.entity.OrderCardAction;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;

public interface OrderCardActionRepository extends JpaRepository<OrderCardAction, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from OrderCardAction a where a.id = :id")
    Optional<OrderCardAction> findLockedById(String id);

}
