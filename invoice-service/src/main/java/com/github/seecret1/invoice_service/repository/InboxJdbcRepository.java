package com.github.seecret1.invoice_service.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InboxJdbcRepository {

    private final JdbcTemplate jdbcTemplate;

    public boolean tryRegister(
            String consumerName,
            String eventId,
            String transactionId,
            String paymentId
    ) {
        int inserted = jdbcTemplate.update("""
                INSERT INTO invoice_bank.transactions_inbox (
                    consumer_name,
                    event_id,
                    transaction_id,
                    payment_id
                )
                VALUES (?, ?, ?, ?)
                ON CONFLICT DO NOTHING
                """,
                consumerName,
                eventId,
                transactionId,
                paymentId
        );

        return inserted == 1;
    }
}
