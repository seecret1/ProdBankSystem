package com.github.seecet1.outbox_service.repository;

import com.github.seecet1.outbox_service.dto.OutboxRetry;
import com.github.seecet1.outbox_service.entity.PaymentOutbox;
import com.github.seecet1.outbox_service.entity.enums.PaymentStatus;
import com.github.seecet1.outbox_service.entity.enums.PaymentType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class PaymentOutboxRepository extends AbstractOutboxJdbcRepository<PaymentOutbox> implements OutboxDeliveryRepository<PaymentOutbox> {

    public PaymentOutboxRepository(@Qualifier("paymentJdbcTemplate") JdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    protected String getTableName() {
        return "payment_bank.payments_outbox";
    }

    public List<PaymentOutbox> claimBatch(int limit, Instant claimedAt, Instant leaseExpiredAt) {
        String sql = """
            WITH candidates AS (
                SELECT id
                FROM payment_bank.payments_outbox
                WHERE processed_at IS NULL
                  AND (publishing_at IS NULL OR publishing_at < ?)
                ORDER BY created_at ASC
                LIMIT ?
                FOR UPDATE SKIP LOCKED
            )
            UPDATE payment_bank.payments_outbox outbox
            SET publishing_at = ?
            FROM candidates
            WHERE outbox.id = candidates.id
            RETURNING outbox.id, outbox.payload, outbox.created_at, outbox.processed_at,
                      outbox.retry_count, outbox.payment_id, outbox.user_id,
                      outbox.source_invoice_id, outbox.destination_invoice_id,
                      outbox.amount, outbox.currency, outbox.status, outbox.event_type
            """;

        return jdbcTemplate.query(
                sql,
                getRowMapper(),
                Timestamp.from(leaseExpiredAt),
                limit,
                Timestamp.from(claimedAt)
        );
    }

    @Override
    public void markProcessedBatch(List<PaymentOutbox> events, Instant processedAt) {
        if (events.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate("""
                UPDATE payment_bank.payments_outbox
                SET processed_at = ?, publishing_at = NULL
                WHERE id = ?
                """, events, events.size(), (statement, event) -> {
            statement.setTimestamp(1, Timestamp.from(processedAt));
            statement.setString(2, event.getId());
        });
    }

    @Override
    public void releaseForRetryBatch(List<OutboxRetry> retries) {
        if (retries.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate("""
                UPDATE payment_bank.payments_outbox
                SET retry_count = COALESCE(retry_count, 0) + 1,
                    error_message = ?,
                    publishing_at = NULL
                WHERE id = ?
                """, retries, retries.size(), (statement, retry) -> {
            statement.setString(1, retry.errorMessage());
            statement.setString(2, retry.outboxId());
        });
    }

    @Override
    protected RowMapper<PaymentOutbox> getRowMapper() {
        return (rs, rowNum) -> PaymentOutbox.builder()
            .id(rs.getString("id"))
            .payload(rs.getString("payload"))
            .createdAt(getInstant(rs, "created_at"))
            .processedAt(getInstant(rs, "processed_at"))
            .retryCount(rs.getObject("retry_count", Integer.class))
            .paymentId(rs.getString("payment_id"))
            .userId(rs.getString("user_id"))
            .sourceInvoiceId(rs.getString("source_invoice_id"))
            .destinationInvoiceId(rs.getString("destination_invoice_id"))
            .amount(rs.getBigDecimal("amount"))
            .currency(rs.getString("currency"))
            .status(PaymentStatus.valueOf(rs.getString("status")))
            .eventType(PaymentType.valueOf(rs.getString("event_type")))
            .build();
    }
}
