package com.github.seecret1.cardservice.repository;

import com.github.seecret1.cardservice.entity.CardActionRequest;
import com.github.seecret1.cardservice.entity.enums.CardActionStatus;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;

public interface CardActionRequestRepository extends JpaRepository<CardActionRequest, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from CardActionRequest a where a.id = :id")
    Optional<CardActionRequest> findLockedById(String id);
    boolean existsByCardIdAndStatus(String cardId, CardActionStatus status);
}
