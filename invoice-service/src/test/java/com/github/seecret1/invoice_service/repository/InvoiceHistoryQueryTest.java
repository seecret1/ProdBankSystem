package com.github.seecret1.invoice_service.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.core.io.ClassPathResource;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

class InvoiceHistoryQueryTest {
    @Test void allowsMultipleAuditRevisionsForTheSameCreditInvoice() {
        var ds = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(ds);
        jdbc.execute("create schema invoice_bank");
        jdbc.execute("create schema invoice_bank_history");
        new ResourceDatabasePopulator(new ClassPathResource(
                "db/migration/v1/V2__init_card_bank_history_shema.sql")).execute(ds);
        jdbc.update("insert into invoice_bank_history.revinfo(rev, revtmstmp) values (1, 0), (2, 0)");
        var insert = "insert into invoice_bank_history.credit_invoices_history " +
                "(id, rev, revtype, user_id, credit_id, credit_type, status, invoice_number, currency, " +
                "balance, credit_limit, available_credit, used_amount) values (?, ?, 0, 'owner', 'credit', " +
                "'CARD', 'ACTIVE', '40817810000000000001', 'RUB', 0, 0, 0, 0)";
        jdbc.update(insert, "invoice", 1);
        jdbc.update(insert, "invoice", 2);

        assertThat(jdbc.queryForObject(
                "select count(*) from invoice_bank_history.credit_invoices_history where id = 'invoice'",
                Long.class)).isEqualTo(2);
    }

    @Test void returnsCurrentAndAuditedOperationsWithoutDuplicatesOrOtherAccounts() throws Exception {
        var ds = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(ds);
        jdbc.execute("create schema invoice_bank");
        jdbc.execute("create schema invoice_bank_history");
        jdbc.execute("create table invoice_bank.operation(id varchar primary key, created_at timestamp)");
        for (String table : new String[] {"invoice_bank.card_invoices", "invoice_bank.credit_invoices", "invoice_bank_history.card_invoices_history", "invoice_bank_history.credit_invoices_history"})
            jdbc.execute("create table " + table + "(id varchar, operation_id varchar)");
        jdbc.execute("insert into invoice_bank.operation values ('old', '2026-01-01'), ('new', '2026-01-02'), ('foreign', '2026-01-03'), ('credit', '2026-01-04')");
        jdbc.execute("insert into invoice_bank.card_invoices values ('mine', 'new'), ('other', 'foreign')");
        jdbc.execute("insert into invoice_bank_history.card_invoices_history values ('mine', 'old'), ('mine', 'new'), ('mine', 'old')");
        jdbc.execute("insert into invoice_bank.credit_invoices values ('mine', 'credit')");
        var query = OperationRepository.class.getMethod("findInvoiceHistory", String.class, boolean.class, Pageable.class).getAnnotation(Query.class);
        var named = new NamedParameterJdbcTemplate(ds);
        var params = Map.of("invoiceId", "mine", "credit", false);
        assertThat(named.query(query.value(), params, (rs, row) -> rs.getString("id"))).containsExactly("new", "old");
        assertThat(named.queryForObject(query.countQuery(), params, Long.class)).isEqualTo(2);
        assertThat(named.query(query.value(), Map.of("invoiceId", "mine", "credit", true), (rs, row) -> rs.getString("id"))).containsExactly("credit");
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/v1/V3__invoice_card_actions.sql")).execute(ds);
        assertThat(jdbc.queryForObject("select count(*) from invoice_bank.invoice_actions", Long.class)).isZero();
    }
}
