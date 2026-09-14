package com.github.seecret1.transaction_service.repository;

import com.github.seecret1.transaction_service.entity.TransactionOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class OutboxJdbcRepository {

    private final JdbcTemplate jdbcTemplate;

    public void saveBatch(List<TransactionOutbox> outboxes) {
        if (outboxes == null || outboxes.isEmpty()) {
            return;
        }

        String sql = """
            INSERT INTO transaction_bank.transactions_outbox (
                id, user_id, payment_id, source_invoice_id, destination_invoice_id,
                amount, currency, payload, created_at, processed_at, publishing_at,
                retry_count, error_message, transaction_id, message_type,
                payment_type, payment_status, status, event_type
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        jdbcTemplate.batchUpdate(sql, outboxes, outboxes.size(), (ps, outbox) -> {
            ps.setString(1, outbox.getId());
            ps.setString(2, outbox.getUserId());
            ps.setString(3, outbox.getPaymentId());
            ps.setString(4, outbox.getSourceInvoiceId());
            ps.setString(5, outbox.getDestinationInvoiceId());
            ps.setBigDecimal(6, outbox.getAmount());
            ps.setString(7, outbox.getCurrency());
            ps.setString(8, outbox.getPayload());
            ps.setTimestamp(9, Timestamp.from(outbox.getCreatedAt() != null ? outbox.getCreatedAt() : Instant.now()));
            ps.setTimestamp(10, outbox.getProcessedAt() != null ? Timestamp.from(outbox.getProcessedAt()) : null);
            ps.setTimestamp(11, outbox.getPublishingAt() != null ? Timestamp.from(outbox.getPublishingAt()) : null);
            ps.setInt(12, outbox.getRetryCount() != null ? outbox.getRetryCount() : 0);
            ps.setString(13, outbox.getErrorMessage());
            ps.setString(14, outbox.getTransactionId());
            ps.setString(15, outbox.getMessageType().name());
            ps.setString(16, outbox.getPaymentType().name());
            ps.setString(17, outbox.getPaymentStatus().name());
            ps.setString(18, outbox.getStatus().name());
            ps.setString(19, outbox.getEventType().name());
        });
    }
}
