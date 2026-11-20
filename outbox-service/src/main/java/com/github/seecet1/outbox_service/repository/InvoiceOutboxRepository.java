package com.github.seecet1.outbox_service.repository;

import com.github.seecet1.outbox_service.dto.OutboxRetry;
import com.github.seecet1.outbox_service.entity.InvoiceOutbox;
import com.github.seecet1.outbox_service.entity.enums.PaymentStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class InvoiceOutboxRepository extends AbstractOutboxJdbcRepository<InvoiceOutbox> implements OutboxDeliveryRepository<InvoiceOutbox> {

    public InvoiceOutboxRepository(@Qualifier("invoiceJdbcTemplate") JdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    protected String getTableName() {
        return "invoice_bank.invoices_outbox";
    }

    public List<InvoiceOutbox> claimBatch(int limit, Instant claimedAt, Instant leaseExpiredAt) {
        String sql = """
            WITH candidates AS (
                SELECT id
                FROM invoice_bank.invoices_outbox
                WHERE processed_at IS NULL
                  AND (publishing_at IS NULL OR publishing_at < ?)
                ORDER BY created_at ASC
                LIMIT ?
                FOR UPDATE SKIP LOCKED
            )
            UPDATE invoice_bank.invoices_outbox outbox
            SET publishing_at = ?
            FROM candidates
            WHERE outbox.id = candidates.id
            RETURNING outbox.id, outbox.payload, outbox.created_at, outbox.processed_at,
                      outbox.retry_count, outbox.invoice_id, outbox.status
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
    public void markProcessedBatch(List<InvoiceOutbox> events, Instant processedAt) {
        if (events.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate("""
                UPDATE invoice_bank.invoices_outbox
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
                UPDATE invoice_bank.invoices_outbox
                SET retry_count = COALESCE(retry_count, 0) + 1,
                    error_message = ?, publishing_at = NULL
                WHERE id = ?
                """, retries, retries.size(), (statement, retry) -> {
            statement.setString(1, retry.errorMessage());
            statement.setString(2, retry.outboxId());
        });
    }

    @Override
    protected RowMapper<InvoiceOutbox> getRowMapper() {
        return (rs, rowNum) -> InvoiceOutbox.builder()
            .id(rs.getString("id"))
            .payload(rs.getString("payload"))
            .createdAt(getInstant(rs, "created_at"))
            .processedAt(getInstant(rs, "processed_at"))
            .retryCount(rs.getObject("retry_count", Integer.class))
            .invoiceId(rs.getString("invoice_id"))
            .status(PaymentStatus.valueOf(rs.getString("status")))
            .build();
    }
}
