package com.github.seecret1.credit_service.repository;

import com.github.seecret1.credit_service.entity.Credit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditRepository extends JpaRepository<Credit, String> {
}
