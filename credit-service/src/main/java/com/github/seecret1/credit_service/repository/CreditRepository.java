package com.github.seecret1.credit_service.repository;

import com.github.seecret1.credit_service.entity.Credit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditRepository extends JpaRepository<Credit, String> {

    List<Credit> findAllByUserIdAndDeletedFalseOrderByCreatedAtDesc(String userId);

    Optional<Credit> findByIdAndUserIdAndDeletedFalse(String id, String userId);
}
