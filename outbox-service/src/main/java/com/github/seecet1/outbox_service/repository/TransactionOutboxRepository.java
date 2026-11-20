package com.github.seecet1.outbox_service.repository;

import com.github.seecet1.outbox_service.dto.OutboxRetry;
import com.github.seecet1.outbox_service.entity.TransactionOutbox;
import com.github.seecet1.outbox_service.entity.enums.OutboxMessageType;
import com.github.seecet1.outbox_service.entity.enums.PaymentStatus;
import com.github.seecet1.outbox_service.entity.enums.PaymentType;
import com.github.seecet1.outbox_service.entity.enums.TransactionStatus;
import com.github.seecet1.outbox_service.entity.enums.TransactionType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class TransactionOutboxRepository extends AbstractOutboxJdbcRepository<TransactionOutbox> implements OutboxDeliveryRepository<TransactionOutbox> {

    public TransactionOutboxRepository(@Qualifier("transactionJdbcTemplate") JdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    protected String getTableName() {
        return "transaction_bank.transactions_outbox";
    }

    public List<TransactionOutbox> claimBatch(int limit, Instant claimedAt, Instant leaseExpiredAt) {
        String sql = """
            WITH candidates AS (
                SELECT id
                FROM transaction_bank.transactions_outbox
                WHERE processed_at IS NULL
                  AND (publishing_at IS NULL OR publishing_at < ?)
                ORDER BY created_at ASC
                LIMIT ?
                FOR UPDATE SKIP LOCKED
            )
            UPDATE transaction_bank.transactions_outbox outbox
            SET publishing_at = ?
            FROM candidates
            WHERE outbox.id = candidates.id
            RETURNING outbox.id, outbox.payload, outbox.created_at, outbox.processed_at,
                      outbox.retry_count, outbox.transaction_id, outbox.payment_id,
                      outbox.user_id, outbox.source_invoice_id, outbox.destination_invoice_id,
                      outbox.amount, outbox.currency, outbox.message_type,
                      outbox.payment_type, outbox.payment_status, outbox.status, outbox.event_type
            """;

        return jdbcTemplate.query(
                sql,
                getRowMapper(),
                Timestamp.from(leaseExpiredAt),
                limit,
                Timestamp.from(claimedAt)
        );
    }

    public void markProcessed(TransactionOutbox outbox, Instant processedAt) {
        if (outbox.getMessageType() == OutboxMessageType.TRANSACTION_REQUEST) {
            int updated = jdbcTemplate.update("""
                    WITH updated_transaction AS (
                        UPDATE transaction_bank.transactions
                        SET status = CASE
                            WHEN status = 'PENDING' THEN 'PROCESSING'
                            ELSE status
                        END
                        WHERE id = ?
                        RETURNING id
                    )
                    UPDATE transaction_bank.transactions_outbox
                    SET processed_at = ?, publishing_at = NULL
                    WHERE id = ?
                      AND EXISTS (SELECT 1 FROM updated_transaction)
                    """, outbox.getTransactionId(), Timestamp.from(processedAt), outbox.getId());
            if (updated != 1) {
                throw new IllegalStateException("Transaction not found: " + outbox.getTransactionId());
            }
            return;
        }

        jdbcTemplate.update("""
                UPDATE transaction_bank.transactions_outbox
                SET processed_at = ?, publishing_at = NULL
                WHERE id = ?
                """, Timestamp.from(processedAt), outbox.getId());
    }

    @Override
    public void markProcessedBatch(List<TransactionOutbox> events, Instant processedAt) {
        events.forEach(event -> markProcessed(event, processedAt));
    }

    @Override
    public void releaseForRetryBatch(List<OutboxRetry> retries) {
        if (retries.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate("""
                UPDATE transaction_bank.transactions_outbox
                SET retry_count = COALESCE(retry_count, 0) + 1,
                    error_message = ?, publishing_at = NULL
                WHERE id = ?
                """, retries, retries.size(), (statement, retry) -> {
            statement.setString(1, retry.errorMessage());
            statement.setString(2, retry.outboxId());
        });
    }

    @Override
    protected RowMapper<TransactionOutbox> getRowMapper() {
        return (rs, rowNum) -> TransactionOutbox.builder()
            .id(rs.getString("id"))
            .payload(rs.getString("payload"))
            .createdAt(getInstant(rs, "created_at"))
            .processedAt(getInstant(rs, "processed_at"))
            .retryCount(rs.getObject("retry_count", Integer.class))
            .transactionId(rs.getString("transaction_id"))
            .paymentId(rs.getString("payment_id"))
            .userId(rs.getString("user_id"))
            .sourceInvoiceId(rs.getString("source_invoice_id"))
            .destinationInvoiceId(rs.getString("destination_invoice_id"))
            .amount(rs.getBigDecimal("amount"))
            .currency(rs.getString("currency"))
            .messageType(OutboxMessageType.valueOf(rs.getString("message_type")))
            .paymentType(PaymentType.valueOf(rs.getString("payment_type")))
            .paymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")))
            .status(TransactionStatus.valueOf(rs.getString("status")))
            .eventType(TransactionType.valueOf(rs.getString("event_type")))
            .build();
    }
}
