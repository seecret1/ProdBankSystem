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

    protected abstract String getTableName();

    protected Instant getInstant(ResultSet resultSet, String column) throws SQLException {
        Timestamp timestamp = resultSet.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}
