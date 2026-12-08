package com.github.seecret1.userservice.repository;

import com.github.seecret1.userservice.entity.PersonEventOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PersonEventOutboxRepository extends JpaRepository<PersonEventOutbox, String> {

    @Query(value = "select nextval('person_bank.recipient_event_version_seq')", nativeQuery = true)
    Long nextEventVersion();
}
