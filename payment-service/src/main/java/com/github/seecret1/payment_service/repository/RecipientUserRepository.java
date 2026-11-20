package com.github.seecret1.payment_service.repository;

import com.github.seecret1.payment_service.entity.RecipientUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecipientUserRepository extends JpaRepository<RecipientUser, String> {

    Optional<RecipientUser> findByPhoneLookupKeyAndActiveTrue(String phoneLookupKey);
}
