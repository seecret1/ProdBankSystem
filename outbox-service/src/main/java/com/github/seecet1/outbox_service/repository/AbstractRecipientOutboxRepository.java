package com.github.seecet1.outbox_service.repository;

import com.github.seecet1.outbox_service.dto.OutboxRetry;
import com.github.seecet1.outbox_service.entity.RecipientOutbox;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

public abstract class AbstractRecipientOutboxRepository extends AbstractOutboxJdbcRepository<RecipientOutbox> implements OutboxDeliveryRepository<RecipientOutbox> {

    protected AbstractRecipientOutboxRepository(JdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    public List<RecipientOutbox> claimBatch(int limit, Instant claimedAt, Instant leaseExpiredAt) {
        String table = getTableName();
        String sql = """
                WITH candidates AS (
                    SELECT id
                    FROM %s
                    WHERE processed_at IS NULL
                      AND (publishing_at IS NULL OR publishing_at < ?)
                    ORDER BY event_version ASC
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                )
                UPDATE %s outbox
                SET publishing_at = ?
                FROM candidates
                WHERE outbox.id = candidates.id
                RETURNING outbox.id, outbox.aggregate_key, outbox.event_version,
                          outbox.topic, outbox.payload, outbox.created_at,
                          outbox.processed_at, outbox.publishing_at,
                          outbox.retry_count, outbox.error_message
                """.formatted(table, table);

        return jdbcTemplate.query(
                sql,
                getRowMapper(),
                Timestamp.from(leaseExpiredAt),
                limit,
                Timestamp.from(claimedAt)
        );
    }

    @Override
    public void markProcessedBatch(List<RecipientOutbox> events, Instant processedAt) {
        if (events.isEmpty()) {
            return;
        }
        String sql = """
                UPDATE %s
                SET processed_at = ?, publishing_at = NULL, error_message = NULL
                WHERE id = ?
                """.formatted(getTableName());
        jdbcTemplate.batchUpdate(sql, events, events.size(), (statement, event) -> {
            statement.setTimestamp(1, Timestamp.from(processedAt));
            statement.setString(2, event.getId());
        });
    }

    @Override
    public void releaseForRetryBatch(List<OutboxRetry> retries) {
        if (retries.isEmpty()) {
            return;
        }
        String sql = """
                UPDATE %s
                SET retry_count = COALESCE(retry_count, 0) + 1,
                    error_message = ?, publishing_at = NULL
                WHERE id = ?
                """.formatted(getTableName());
        jdbcTemplate.batchUpdate(sql, retries, retries.size(), (statement, retry) -> {
            statement.setString(1, retry.errorMessage());
            statement.setString(2, retry.outboxId());
        });
    }

    @Override
    protected RowMapper<RecipientOutbox> getRowMapper() {
        return (resultSet, rowNumber) -> RecipientOutbox.builder()
                .id(resultSet.getString("id"))
                .aggregateKey(resultSet.getString("aggregate_key"))
                .eventVersion(resultSet.getObject("event_version", Long.class))
                .topic(resultSet.getString("topic"))
                .payload(resultSet.getString("payload"))
                .createdAt(getInstant(resultSet, "created_at"))
                .processedAt(getInstant(resultSet, "processed_at"))
                .publishingAt(getInstant(resultSet, "publishing_at"))
                .retryCount(resultSet.getObject("retry_count", Integer.class))
                .errorMessage(resultSet.getString("error_message"))
                .build();
    }
}
