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
        var baseInsert = "insert into invoice_bank_history.invoices_history " +
                "(id, rev, revtype, user_id, deleted, created_at, updated_at, status, invoice_number, currency, balance, invoice_type) " +
                "values (?, ?, 0, 'owner', false, CURRENT_TIMESTAMP, NULL, 'ACTIVE', ?, 'RUB', 0, 'CREDIT')";
        jdbc.update(baseInsert, "invoice", 1, "40817810000000000001");
        jdbc.update(baseInsert, "invoice", 2, "40817810000000000001");
        var creditInsert = "insert into invoice_bank_history.credit_invoices_history " +
                "(invoice_id, rev, credit_id, credit_type, credit_limit, available_credit, used_amount) " +
                "values (?, ?, 'credit', 'CARD', 0, 0, 0)";
        jdbc.update(creditInsert, "invoice", 1);
        jdbc.update(creditInsert, "invoice", 2);

        assertThat(jdbc.queryForObject(
                "select count(*) from invoice_bank_history.credit_invoices_history where invoice_id = 'invoice'",
                Long.class)).isEqualTo(2);
    }

    @Test void returnsCurrentAndAuditedOperationsWithoutDuplicatesOrOtherAccounts() throws Exception {
        var ds = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(ds);
        jdbc.execute("create schema invoice_bank");
        jdbc.execute("create schema invoice_bank_history");
        jdbc.execute("create table invoice_bank.operation(id varchar primary key, created_at timestamp)");
        jdbc.execute("create table invoice_bank.invoices(id varchar, operation_id varchar)");
        jdbc.execute("create table invoice_bank_history.invoices_history(id varchar, operation_id varchar)");
        jdbc.execute("insert into invoice_bank.operation values ('old', '2026-01-01'), ('new', '2026-01-02'), ('foreign', '2026-01-03'), ('credit', '2026-01-04')");
        jdbc.execute("insert into invoice_bank.invoices values ('mine', 'new'), ('other', 'foreign'), ('credit-account', 'credit')");
        jdbc.execute("insert into invoice_bank_history.invoices_history values ('mine', 'old'), ('mine', 'new'), ('mine', 'old')");
        var query = OperationRepository.class.getMethod("findInvoiceHistory", String.class, Pageable.class).getAnnotation(Query.class);
        var named = new NamedParameterJdbcTemplate(ds);
        var params = Map.of("invoiceId", "mine");
        assertThat(named.query(query.value(), params, (rs, row) -> rs.getString("id"))).containsExactly("new", "old");
        assertThat(named.queryForObject(query.countQuery(), params, Long.class)).isEqualTo(2);
        assertThat(named.query(query.value(), Map.of("invoiceId", "credit-account"), (rs, row) -> rs.getString("id"))).containsExactly("credit");
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/v1/V3__invoice_card_actions.sql")).execute(ds);
        assertThat(jdbc.queryForObject("select count(*) from invoice_bank.invoice_actions", Long.class)).isZero();
    }
}
