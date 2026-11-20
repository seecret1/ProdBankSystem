package com.github.seecet1.outbox_service.repository;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserRecipientOutboxRepository extends AbstractRecipientOutboxRepository {

    public UserRecipientOutboxRepository(
            @Qualifier("userJdbcTemplate") JdbcTemplate jdbcTemplate
    ) {
        super(jdbcTemplate);
    }

    @Override
    protected String getTableName() {
        return "person_bank.recipient_events_outbox";
    }
}
