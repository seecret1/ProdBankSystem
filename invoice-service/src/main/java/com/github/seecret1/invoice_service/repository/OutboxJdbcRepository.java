package com.github.seecret1.invoice_service.repository;

import com.github.seecret1.invoice_service.entity.InvoiceOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class OutboxJdbcRepository {

    private final JdbcTemplate jdbcTemplate;

    public void save(InvoiceOutbox outbox) {
        String sql = """
                INSERT INTO invoice_bank.invoices_outbox (
                    id, user_id, payment_id, invoice_id, source_invoice_id,
                    destination_invoice_id, amount, currency, status, payload,
                    created_at, processed_at, publishing_at, retry_count, error_message
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?)
                """;
        jdbcTemplate.update(sql, ps -> {
            ps.setString(1, outbox.getId());
            ps.setString(2, outbox.getUserId());
            ps.setString(3, outbox.getPaymentId());
            ps.setString(4, outbox.getInvoiceId());
            ps.setString(5, outbox.getSourceInvoiceId());
            ps.setString(6, outbox.getDestinationInvoiceId());
            ps.setBigDecimal(7, outbox.getAmount());
            ps.setString(8, outbox.getCurrency());
            ps.setString(9, outbox.getStatus().name());
            ps.setString(10, outbox.getPayload());
            ps.setTimestamp(11, Timestamp.from(
                    outbox.getCreatedAt() != null ? outbox.getCreatedAt() : Instant.now()
            ));
            ps.setTimestamp(12, null);
            ps.setTimestamp(13, null);
            ps.setInt(14, 0);
            ps.setString(15, null);
        });
    }

    public void saveBatch(List<InvoiceOutbox> outboxes) {
        if (outboxes == null || outboxes.isEmpty()) {
            return;
        }

        String sql = """
                INSERT INTO invoice_bank.invoices_outbox (
                    id, user_id, payment_id, invoice_id, source_invoice_id,
                    destination_invoice_id, amount, currency, status, payload,
                    created_at, processed_at, publishing_at, retry_count, error_message
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?)
                """;
        jdbcTemplate.batchUpdate(sql, outboxes, outboxes.size(), (ps, outbox) -> {
            ps.setString(1, outbox.getId());
            ps.setString(2, outbox.getUserId());
            ps.setString(3, outbox.getPaymentId());
            ps.setString(4, outbox.getInvoiceId());
            ps.setString(5, outbox.getSourceInvoiceId());
            ps.setString(6, outbox.getDestinationInvoiceId());
            ps.setBigDecimal(7, outbox.getAmount());
            ps.setString(8, outbox.getCurrency());
            ps.setString(9, outbox.getStatus().name());
            ps.setString(10, outbox.getPayload());
            ps.setTimestamp(11, Timestamp.from(
                    outbox.getCreatedAt() != null ? outbox.getCreatedAt() : Instant.now()
            ));
            ps.setTimestamp(12, null);
            ps.setTimestamp(13, null);
            ps.setInt(14, 0);
            ps.setString(15, null);
        });
    }
}
