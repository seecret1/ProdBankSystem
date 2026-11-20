package com.github.seecet1.outbox_service.config.datasource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
public class JdbcTemplateConfig {

    @Bean
    public JdbcTemplate cardJdbcTemplate(
            @Qualifier("cardDataSource") DataSource dataSource
    ) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public JdbcTemplate userJdbcTemplate(
            @Qualifier("userDataSource") DataSource dataSource
    ) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public JdbcTemplate paymentJdbcTemplate(
            @Qualifier("paymentDataSource") DataSource dataSource
    ) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public JdbcTemplate transactionJdbcTemplate(
            @Qualifier("transactionDataSource") DataSource dataSource
    ) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public JdbcTemplate invoiceJdbcTemplate(
            @Qualifier("invoiceDataSource") DataSource dataSource
    ) {
        return new JdbcTemplate(dataSource);
    }
}
