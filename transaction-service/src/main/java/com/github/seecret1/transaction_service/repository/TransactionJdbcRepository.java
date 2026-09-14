package com.github.seecret1.transaction_service.repository;

import com.github.seecret1.transaction_service.entity.Transaction;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class TransactionJdbcRepository {

    private final JdbcTemplate jdbcTemplate;

    public void saveBatch(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return;
        }

        String sql = """
                INSERT INTO transaction_bank.transactions (
                    id, user_id, payment_id, source_invoice_id, destination_invoice_id,
                    amount, currency, payment_type, payment_status,
                    transaction_type, status, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.batchUpdate(sql, transactions, transactions.size(), (ps, transaction) -> {
            ps.setString(1, transaction.getId());
            ps.setString(2, transaction.getUserId());
            ps.setString(3, transaction.getPaymentId());
            ps.setString(4, transaction.getSourceInvoiceId());
            ps.setString(5, transaction.getDestinationInvoiceId());
            ps.setBigDecimal(6, transaction.getAmount());
            ps.setString(7, transaction.getCurrency());
            ps.setString(8, transaction.getPaymentType().name());
            ps.setString(9, transaction.getPaymentStatus().name());
            ps.setString(10, transaction.getTransactionType().name());
            ps.setString(11, transaction.getStatus().name());
            ps.setTimestamp(12, Timestamp.from(
                    transaction.getCreatedAt() != null ? transaction.getCreatedAt() : Instant.now()
            ));
        });
    }

    public void updateBatch(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return;
        }

        String values = transactions.stream()
                .map(transaction -> "(?, ?, ?)")
                .collect(Collectors.joining(", "));
        String sql = """
                UPDATE transaction_bank.transactions AS tx
                SET status = updates.status,
                    payment_status = updates.payment_status
                FROM (VALUES %s) AS updates(id, status, payment_status)
                WHERE tx.id = updates.id
                RETURNING tx.id
                """.formatted(values);

        Object[] parameters = transactions.stream()
                .flatMap(transaction -> java.util.stream.Stream.of(
                        transaction.getId(),
                        transaction.getStatus().name(),
                        transaction.getPaymentStatus().name()
                ))
                .toArray();

        Set<String> updatedIds = new HashSet<>(jdbcTemplate.queryForList(sql, String.class, parameters));
        Set<String> requestedIds = transactions.stream()
                .map(Transaction::getId)
                .collect(Collectors.toSet());
        requestedIds.removeAll(updatedIds);
        if (!requestedIds.isEmpty()) {
            throw new IllegalStateException("Transactions not found: " + requestedIds);
        }
    }
}
