package com.github.seecet1.outbox_service.repository;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CardRecipientOutboxRepository extends AbstractRecipientOutboxRepository {

    public CardRecipientOutboxRepository(
            @Qualifier("cardJdbcTemplate") JdbcTemplate jdbcTemplate
    ) {
        super(jdbcTemplate);
    }

    @Override
    protected String getTableName() {
        return "card_bank.recipient_events_outbox";
    }
}
