package com.github.seecret1.transaction_service.repository;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Collection;

public abstract class AbstractJdbcRepository {

    protected final JdbcTemplate jdbcTemplate;

    protected AbstractJdbcRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    protected static boolean isEmpty(Collection<?> values) {
        return values == null || values.isEmpty();
    }
}
