package com.github.seecret1.transaction_service.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class InboxJdbcRepository extends AbstractJdbcRepository {

    public InboxJdbcRepository(JdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    public boolean tryRegister(
            String consumerName,
            String eventId,
            String paymentId
    ) {
        int inserted = jdbcTemplate.update("""
                INSERT INTO transaction_bank.transactions_inbox (
                    consumer_name,
                    event_id,
                    payment_id
                )
                VALUES (?, ?, ?)
                ON CONFLICT (consumer_name, event_id) DO NOTHING
                """,
                consumerName,
                eventId,
                paymentId
        );

        return inserted == 1;
    }
}
