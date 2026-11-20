package com.github.seecret1.invoice_service.repository;

import com.github.seecret1.invoice_service.entity.RecipientEventOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RecipientEventOutboxRepository extends JpaRepository<RecipientEventOutbox, String> {

    @Query(value = "select nextval('invoice_bank.recipient_event_version_seq')", nativeQuery = true)
    Long nextEventVersion();
}
