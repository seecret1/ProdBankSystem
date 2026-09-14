package com.github.seecet1.outbox_service.repository;

import com.github.seecet1.outbox_service.entity.BaseOutboxEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;

public abstract class AbstractOutboxJdbcRepository<T extends BaseOutboxEntity> {

    protected final JdbcTemplate jdbcTemplate;

    public AbstractOutboxJdbcRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    protected abstract RowMapper<T> getRowMapper();

    public void updateProcessedAt(String id, Instant processedAt) {
        String sql = """
            UPDATE %s
            SET processed_at = ?
            WHERE id = ?
            """.formatted(getTableName());

        jdbcTemplate.update(sql, Timestamp.from(processedAt), id);
    }

    public void updateRetry(String id, String errorMessage) {
        String sql = """
                UPDATE %s
                SET retry_count = COALESCE(retry_count, 0) + 1,
                    error_message = ?
                WHERE id = ?
                """.formatted(getTableName());

        jdbcTemplate.update(sql, errorMessage, id);
    }

    protected abstract String getTableName();

    protected Instant getInstant(ResultSet resultSet, String column) throws SQLException {
        Timestamp timestamp = resultSet.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}
