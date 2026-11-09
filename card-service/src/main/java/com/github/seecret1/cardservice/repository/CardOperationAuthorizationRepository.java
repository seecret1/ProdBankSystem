package com.github.seecret1.cardservice.repository;

import com.github.seecret1.cardservice.entity.CardOperationAuthorization;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CardOperationAuthorizationRepository extends JpaRepository<CardOperationAuthorization, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from CardOperationAuthorization a where a.tokenHash = :tokenHash")
    Optional<CardOperationAuthorization> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);
}
