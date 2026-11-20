package com.github.seecret1.payment_service.repository;

import com.github.seecret1.payment_service.entity.RecipientCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface RecipientCardRepository extends JpaRepository<RecipientCard, String> {

    Optional<RecipientCard> findByCardLookupKeyAndActiveTrueAndDateExpiryGreaterThanEqual(
            String cardLookupKey,
            LocalDate currentDate
    );
}
