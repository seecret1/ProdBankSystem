package com.github.seecret1.userservice.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class PersonJdbcOutboxRepository {

    private static final String TABLE = "person_bank.recipient_events_outbox";

    private final JdbcTemplate jdbcTemplate;

    public List<RecipientEvent> claimBatch(int limit, Instant claimedAt, Instant leaseExpiredAt) {
        String sql = """
                WITH candidates AS (
                    SELECT id
                    FROM %s
                    WHERE processed_at IS NULL
                      AND (publishing_at IS NULL OR publishing_at < ?)
                    ORDER BY event_version
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                )
                UPDATE %s outbox
                SET publishing_at = ?
                FROM candidates
                WHERE outbox.id = candidates.id
                RETURNING outbox.id, outbox.aggregate_key, outbox.topic, outbox.payload
                """.formatted(TABLE, TABLE);

        return jdbcTemplate.query(
                sql,
                (resultSet, rowNumber) -> new RecipientEvent(
                        resultSet.getString("id"),
                        resultSet.getString("aggregate_key"),
                        resultSet.getString("topic"),
                        resultSet.getString("payload")
                ),
                Timestamp.from(leaseExpiredAt),
                limit,
                Timestamp.from(claimedAt)
        );
    }

    public void markDelivered(List<String> eventIds, Instant processedAt) {
        if (eventIds.isEmpty()) {
            return;
        }

        String sql = """
                UPDATE %s
                SET processed_at = ?, publishing_at = NULL, error_message = NULL
                WHERE id = ?
                """.formatted(TABLE);
        jdbcTemplate.batchUpdate(sql, eventIds, eventIds.size(), (statement, eventId) -> {
            statement.setTimestamp(1, Timestamp.from(processedAt));
            statement.setString(2, eventId);
        });
    }

    public void releaseFailed(List<RecipientEventsOutboxFailure> failures) {
        if (failures.isEmpty()) {
            return;
        }

        String sql = """
                UPDATE %s
                SET retry_count = retry_count + 1,
                    error_message = ?,
                    publishing_at = NULL
                WHERE id = ?
                """.formatted(TABLE);
        jdbcTemplate.batchUpdate(sql, failures, failures.size(), (statement, failure) -> {
            statement.setString(1, failure.errorMessage());
            statement.setString(2, failure.id());
        });
    }
}
