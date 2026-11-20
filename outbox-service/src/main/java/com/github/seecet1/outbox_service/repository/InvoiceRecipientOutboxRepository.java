package com.github.seecet1.outbox_service.repository;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class InvoiceRecipientOutboxRepository extends AbstractRecipientOutboxRepository {

    public InvoiceRecipientOutboxRepository(
            @Qualifier("invoiceJdbcTemplate") JdbcTemplate jdbcTemplate
    ) {
        super(jdbcTemplate);
    }

    @Override
    protected String getTableName() {
        return "invoice_bank.recipient_events_outbox";
    }
}
